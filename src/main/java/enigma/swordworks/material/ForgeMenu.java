package enigma.swordworks.material;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.NonNull;

import java.util.Objects;

public final class ForgeMenu extends AbstractContainerMenu {
    private static final int GRIP = 64, RESULT = 65, PLAYER = 66;
    private final SimpleContainer table = new SimpleContainer(PLAYER);
    private final ContainerLevelAccess access;
    private long previewMask;
    private Material previewMaterial;
    private ItemStack cachedPreview = ItemStack.EMPTY;

    public ForgeMenu(int id, Inventory inv) {
        this(id, inv, ContainerLevelAccess.NULL);
    }

    ForgeMenu(int id, Inventory inv, ContainerLevelAccess access) {
        super(BladeForge.MENU, id);
        this.access = access;
        for (int i = 0; i < 64; i++) {
            addInput(i, 6 + i % 8 * 18, 20 + i / 8 * 18);
        }
        addInput(GRIP, 60, 166);
        addInput(RESULT, 239, 27);
        addStandardInventorySlots(inv, 154, 98);
    }

    private void addInput(int index, int x, int y) {
        addSlot(new Slot(table, index, x, y) {
            @Override
            public boolean mayPlace(@NonNull ItemStack stack) {
                if (index == RESULT) return false;
                if (index == GRIP) return stack.is(Items.STICK);
                return stack.is(AlloyCrafting.PIECE) && stack.get(AlloyData.ALLOY) != null;
            }
            @Override
            public int getMaxStackSize() { return index == RESULT ? 1 : super.getMaxStackSize(); }
        });
    }

    private long mask() {
        long mask = 0;
        Material alloy = table.getItem(BladeShape.ROOT).get(AlloyData.ALLOY);
        if (alloy == null) return 0;
        for (int i = 0; i < 64; i++) {
            ItemStack stack = table.getItem(i);
            if (stack.isEmpty()) continue;
            if (!stack.is(AlloyCrafting.PIECE) || !alloy.equals(stack.get(AlloyData.ALLOY))) return 0;
            mask |= 1L << i;
        }
        return mask;
    }

    public boolean canForge() {
        return table.getItem(RESULT).isEmpty() && table.getItem(GRIP).is(Items.STICK)
                && BladeShape.measure(mask()) != null;
    }

    public ItemStack preview() {
        ItemStack result = table.getItem(RESULT);
        if (!result.isEmpty()) {
            return result;
        }
        long mask = mask();
        if (mask == 0) {
            return ItemStack.EMPTY;
        }
        Material alloy = table.getItem(BladeShape.ROOT).get(AlloyData.ALLOY);

        if (mask != previewMask || !Objects.equals(alloy, previewMaterial)) {
            previewMask = mask;
            previewMaterial = alloy;
            cachedPreview = AlloyCrafting.forge(alloy, mask);
        }
        return cachedPreview;
    }

    @Override
    public boolean clickMenuButton(@NonNull Player player, int button) {
        if (!(player instanceof ServerPlayer) || player.isSpectator() || button != 0
                || !stillValid(player) || !canForge()) return false;
        long mask = mask();
        var sword = AlloyCrafting.forge(table.getItem(BladeShape.ROOT).get(AlloyData.ALLOY), mask);
        for (int i = 0; i < 64; i++) {
            if ((mask & (1L << i)) != 0) table.removeItem(i, 1);
        }
        table.removeItem(GRIP, 1);
        table.setItem(RESULT, sword);
        broadcastChanges();
        return true;
    }

    @Override
    public boolean stillValid(@NonNull Player player) { return stillValid(access, player, BladeForge.BLOCK); }

    @Override
    public void removed(@NonNull Player player) {
        super.removed(player);
        if (player instanceof ServerPlayer) clearContainer(player, table);
    }

    @Override
    public @NonNull ItemStack quickMoveStack(@NonNull Player player, int index) {
        Slot slot = getSlot(index);
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack original = stack.copy();
        boolean moved;
        if (index < PLAYER) moved = moveItemStackTo(stack, PLAYER, slots.size(), true);
        else if (getSlot(GRIP).mayPlace(stack)) moved = moveItemStackTo(stack, GRIP, RESULT, false);
        else if (getSlot(0).mayPlace(stack)) moved = moveItemStackTo(stack, 0, GRIP, false);
        else return ItemStack.EMPTY;
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}

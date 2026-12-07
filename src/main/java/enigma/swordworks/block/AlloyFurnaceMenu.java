package enigma.swordworks.block;

import enigma.swordworks.SwordWorks;
import enigma.swordworks.material.FurnaceInventory;
import enigma.swordworks.material.MaterialInputs;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class AlloyFurnaceMenu extends AbstractContainerMenu {
    public static final int START = 0;
    private static final int EMPTY = 0;
    private static final int LOADED = 1;
    private static final int RUNNING = 2;
    private static final int READY = 3;

    private final AlloyFurnaceEntity entity;
    private final FurnaceInventory inventory;
    private final SimpleContainerData data = new SimpleContainerData(3);

    public AlloyFurnaceMenu(int id, Inventory playerInventory)
    {
        this(id, playerInventory, null);
        addStandardInventorySlots(playerInventory, 8, 116);
    }

    private void addFurnaceSlot(int inventorySlot, int x, int y) {
        addSlot(new Slot(this.inventory, inventorySlot, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return AlloyFurnaceMenu.this.inventory.canPlaceItem(inventorySlot, stack);
            }
        });
    }

    public AlloyFurnaceMenu(int id, Inventory playerInventory, AlloyFurnaceEntity entity) {
        super(SwordWorks.ALLOY_FURNACE_MENU, id);
        this.entity = entity;
        this.inventory = entity == null ? new FurnaceInventory() : entity.inventory();

        addFurnaceSlot(FurnaceInventory.INPUT,    10, 20);
        addFurnaceSlot(FurnaceInventory.INPUT_2,  10, 42);
        addFurnaceSlot(FurnaceInventory.INPUT_3,  10, 64);
        addFurnaceSlot(FurnaceInventory.FUEL,     89, 69);
        addFurnaceSlot(FurnaceInventory.RESULT,  148, 42);

        addStandardInventorySlots(playerInventory, 8, 116);
        addDataSlots(data);
        updateData();
    }

    private void updateData() {
        if (entity == null){ 
            return;
        }

        var batch = inventory.batch();
        boolean outputWaiting = !inventory.getItem(FurnaceInventory.OUTPUT).isEmpty() || !inventory.getItem(FurnaceInventory.RESULT).isEmpty();

        int state = EMPTY;
        if (outputWaiting || batch.isReady()) {
            state = READY;
        }
        else if (batch.isRunning()) {
            state = RUNNING;
        }
        else if (batch.canStart()) {
            state = LOADED;
        }

        data.set(0, state);
        data.set(1, state == READY ? 100 : (int) (batch.progress() * 100));
        data.set(2, entity.fuelTicks() > 0 ? 1 : 0);
    }

    public boolean isLit() {
        return data.get(2) != 0;
    }

    @Override
    public void broadcastChanges() {
        updateData();
        super.broadcastChanges();
    }

    public int state() {
        return data.get(0);
    }

    public int progress() {
        return data.get(1);
    }

    public boolean canPress(int button) {
        if (button != START || state() == RUNNING || state() == READY) return false;

        return state() == LOADED || getSlot(0).hasItem() || getSlot(1).hasItem() || getSlot(2).hasItem();
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (entity == null || player.isSpectator() || !stillValid(player)) {
            return false;
        }

        updateData();
        if (!canPress(button) || !inventory.start()){
            return false;
        }
        broadcastChanges();
        return true;
    }
    @SuppressWarnings("unused")
    private static void give(Player player, ItemStack stack) {
        player.getInventory().add(stack);
        if (!stack.isEmpty()) {
            Containers.dropItemStack(player.level(), player.getX(), player.getY(), player.getZ(), stack);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return entity == null || Container.stillValidBlockEntity(entity, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot source = getSlot(index);
        if (!source.hasItem()){
            return ItemStack.EMPTY;
        }
        ItemStack stack = source.getItem();
        ItemStack original = stack.copy();
        boolean moved;

        if (index < 5) {
            moved = moveItemStackTo(stack, 5, slots.size(), true);
        } 
        else if (MaterialInputs.accepts(stack)) {
            moved = moveItemStackTo(stack, 0, 3, false);
        } 
        else if (getSlot(3).mayPlace(stack)) {
            moved = moveItemStackTo(stack, 3, 4, false);
        } 
        else {
            return ItemStack.EMPTY;
        }

        if (!moved){ 
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            source.set(ItemStack.EMPTY);
        } 
        else {
            source.setChanged();
        }

        source.onTake(player, stack);
        return original;
    }
}
package enigma.swordworks.material;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import enigma.swordworks.block.AlloyFurnaceBlock;
import org.jspecify.annotations.NonNull;

import java.util.Optional;
import java.util.ArrayList;
import java.util.List;;

public final class FurnaceInventory extends SimpleContainer {

    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    public static final int FUEL = 2;
    public static final int INPUT_2 = 3;
    public static final int INPUT_3 = 4;
    public static final int RESULT = 5;

    private static final int[] MATERIAL_SLOTS = {INPUT, INPUT_2, INPUT_3};

    public static final Codec<FurnaceInventory> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    AlloyFurnace.CODEC.fieldOf("batch")
                            .forGetter(inv -> inv.furnace),
                    ItemStack.CODEC.optionalFieldOf("input")
                            .forGetter(inv -> inv.savedStack(INPUT)),
                    ItemStack.CODEC.optionalFieldOf("output")
                            .forGetter(inv -> inv.savedStack(OUTPUT)),
                    ItemStack.CODEC.optionalFieldOf("fuel_slot")
                            .forGetter(inv -> inv.savedStack(FUEL)),
                    ItemStack.CODEC.optionalFieldOf("input_2")
                            .forGetter(inv -> inv.savedStack(INPUT_2)),
                    ItemStack.CODEC.optionalFieldOf("input_3")
                            .forGetter(inv -> inv.savedStack(INPUT_3)),
                    ItemStack.CODEC.optionalFieldOf("result")
                            .forGetter(inv -> inv.savedStack(RESULT)),
                    Codec.intRange(0, Integer.MAX_VALUE)
                            .optionalFieldOf("pending_pieces", 0).forGetter(inv -> inv.pendingPieces),
                    ItemStack.CODEC.listOf()
                            .optionalFieldOf("reserved", List.of()).forGetter(inv -> inv.reserved)
            ).apply(instance, FurnaceInventory::new));

    public FurnaceInventory() {
        this(new AlloyFurnace(),Optional.empty(),Optional.empty(),Optional.empty(),Optional.empty(),Optional.empty(),Optional.empty(),0, List.of());
    }

    private FurnaceInventory(AlloyFurnace furnace,Optional<ItemStack> input,Optional<ItemStack> output,Optional<ItemStack> fuel,Optional<ItemStack> input2,Optional<ItemStack> input3,Optional<ItemStack> result,int pendingPieces, List<ItemStack> reserved) {
        super(6);
        this.furnace = furnace;
        this.pendingPieces = pendingPieces;
        this.reserved.addAll(reserved);

        input.ifPresent(stack -> setItem(INPUT, stack));
        output.ifPresent(stack -> setItem(OUTPUT, stack));
        fuel.ifPresent(stack -> setItem(FUEL, stack));
        input2.ifPresent(stack -> setItem(INPUT_2, stack));
        input3.ifPresent(stack -> setItem(INPUT_3, stack));
        result.ifPresent(stack -> setItem(RESULT, stack));
    }

    private Optional<ItemStack> savedStack(int slot){
        ItemStack stack = getItem(slot);
        return stack.isEmpty()?Optional.empty():Optional.of(stack);
    }

    private final AlloyFurnace furnace;
    private int pendingPieces;
    private final List<ItemStack> reserved = new ArrayList<>();
    private Runnable onChange;

    public void onChange(Runnable action) {
        onChange = action;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (onChange != null) {
            onChange.run();
        }
    }

    @Override
    public boolean canPlaceItem(int slot, @NonNull ItemStack stack) {
        return switch (slot) {
            case INPUT, INPUT_2, INPUT_3 -> MaterialInputs.accepts(stack);
            case FUEL -> AlloyFurnaceBlock.fuelOf(stack) != Fuel.NONE;
            default -> false;
        };
    }
    public void fillResult() {
        if (!getItem(RESULT).isEmpty()){
            return;
        }
        if (pendingPieces == 0) {
            if (!furnace.isReady()){
                return;
            }
            Material batch = furnace.finish();
            reserved.clear();
            pendingPieces = AlloyData.pieceCount(batch.amount());
            if(pendingPieces == 0){
                setChanged();
                return;
            }
            setItem(OUTPUT, AlloyCrafting.pieces(batch, 1));
        }

        ItemStack stored = getItem(OUTPUT);
        if(stored.isEmpty()){
            return ;
        }
        int count = Math.min(pendingPieces, stored.getMaxStackSize());
        ItemStack result = stored.copy();
        result.setCount(count);
        pendingPieces -=  count;
        if(pendingPieces == 0){
            removeItemNoUpdate(OUTPUT);
        }

        setItem(RESULT, result);
        setChanged();
    }

    public boolean start() {
        if (furnace.isRunning() || pendingPieces > 0 || !getItem(OUTPUT).isEmpty() || !getItem(RESULT).isEmpty()) {
            return false;
        }

        boolean hasMaterial = furnace.canStart();

        for (int slot : MATERIAL_SLOTS) {
            ItemStack stack = getItem(slot);
            if (stack.isEmpty()){
                continue;
            }
            if (!MaterialInputs.accepts(stack)){
                return false;
            }
            hasMaterial = true;
        }

        if (!hasMaterial){
            return false;
        }

        for (int slot : MATERIAL_SLOTS) {
            ItemStack stack = getItem(slot);
            if (stack.isEmpty()){
                continue;
            }

            MaterialInputs.addStack(furnace, stack);
            reserved.add(removeItemNoUpdate(slot));
        }

        furnace.start(furnace.processingTime());
        setChanged();
        return true;
    }


    public AlloyFurnace batch() {
        return furnace;
    }

    public void tick(Fuel fuel){
        if(furnace.tick(fuel)){
            setChanged();
        }
    }

    public List<ItemStack> takeDrops() {
        List<ItemStack> drops = new ArrayList<>();

        for (int slot : MATERIAL_SLOTS) {
            if (!getItem(slot).isEmpty()) {
                drops.add(removeItemNoUpdate(slot));
            }
        }

        if (!getItem(FUEL).isEmpty()) {
            drops.add(removeItemNoUpdate(FUEL));
        }

        while (true) {
            fillResult();
            ItemStack result = removeItemNoUpdate(RESULT);

            if (result.isEmpty()) {
                break;
            }
            drops.add(result);
        }

        if (furnace.isRunning()) {
            drops.addAll(reserved);
        }

        reserved.clear();
        return drops;
    }
}

package enigma.swordworks.material;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import enigma.swordworks.block.AlloyFurnaceBlock;
import org.jspecify.annotations.NonNull;

import java.util.Optional;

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
                            .forGetter(inv -> inv.savedStack(RESULT))
            ).apply(instance, FurnaceInventory::new));

    public FurnaceInventory() {
        this(new AlloyFurnace(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
    }

    private FurnaceInventory(AlloyFurnace furnace, Optional<ItemStack> input, Optional<ItemStack> output, Optional<ItemStack> fuel,
                             Optional<ItemStack> input2, Optional<ItemStack> input3, Optional<ItemStack> result) {
        super(6);
        this.furnace = furnace;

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
        if (getItem(OUTPUT).isEmpty()) {
            if (!furnace.isReady()){
                return;
            }
            setItem(OUTPUT, AlloyBillet.ITEM.cast(furnace.finish()));
        }

        ItemStack stored = getItem(OUTPUT);
        Material batch = stored.get(AlloyBillet.ALLOY);
        if (batch == null){
            return;
        }
        int remaining = Math.toIntExact(Math.round(batch.amount() * stored.getCount()));
        if (remaining <= 0){
            return;
        }

        Material unit = new Material(batch.comp(), batch.purity(), 1.0, batch.name(), batch.blazeShare());

        ItemStack result = AlloyBillet.ITEM.cast(unit);
        int count = Math.min(remaining, result.getMaxStackSize());
        result.setCount(count);

        int leftover = remaining - count;
        if (leftover == 0) {
            removeItemNoUpdate(OUTPUT);
        }
        else {
            Material rest = new Material(batch.comp(), batch.purity(), leftover, batch.name(), batch.blazeShare());
            setItem(OUTPUT, AlloyBillet.ITEM.cast(rest));
        }

        setItem(RESULT, result);
        setChanged();
    }

    public boolean start() {
        if (furnace.isRunning() || !getItem(OUTPUT).isEmpty() || !getItem(RESULT).isEmpty()) {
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
            removeItemNoUpdate(slot);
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
}

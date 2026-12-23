package enigma.swordworks.block;

import enigma.swordworks.SwordWorks;
import enigma.swordworks.material.Fuel;
import enigma.swordworks.material.FurnaceInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

public final class AlloyFurnaceEntity extends BlockEntity {
    private FurnaceInventory inventory = new FurnaceInventory();
    private Fuel fuel = Fuel.NONE;
    private int fuelTicks;
    private int fuelDuration;

    public AlloyFurnaceEntity(BlockPos pos, BlockState state) {
        super(SwordWorks.ALLOY_FURNACE_ENTITY, pos, state);
        inventory.onChange(this::setChanged);
    }

    public FurnaceInventory inventory() {
        return inventory;
    }


    public void tick() {
        if (!(getLevel() instanceof ServerLevel level)) {
            return;
        }

        inventory.fillResult();
        var batch = inventory.batch();
        boolean processing = batch.isRunning() && !batch.isReady();

        if (fuelTicks <= 0 && !processing) {
            setLit(level, false);
            return;
        }

        if (fuelTicks > 0) {
            fuelTicks--;
            if (fuelTicks == 0) {
                fuel = Fuel.NONE;
            }
            setChanged();
        }

        if (fuelTicks == 0 && processing) {
            if (lightFuel(level)) {
                setChanged();
            }
        }
        boolean burning = fuelTicks > 0;
        setLit(level, burning);

        if (burning && processing) {
            inventory.tick(fuel);
            if (batch.isReady()) {
                inventory.fillResult();
            }
        }
    }

    private void setLit(ServerLevel level, boolean lit){
        BlockState state = getBlockState();
        if(state.getValue(AlloyFurnaceBlock.LIT)==lit){
            return;
        }
        level.setBlock(getBlockPos(), state.setValue(AlloyFurnaceBlock.LIT, lit), Block.UPDATE_ALL);
    }

    private boolean lightFuel(ServerLevel level) {
        int slot = FurnaceInventory.FUEL;
        ItemStack stack = inventory.getItem(slot);
        Fuel next = AlloyFurnaceBlock.fuelOf(stack);
        if (next == Fuel.NONE) return false;

        var params = new LootParams.Builder(level)
                .withParameter(LootContextParams.BLOCK_ENTITY, this)
                .withParameter(LootContextParams.BLOCK_STATE, getBlockState())
                .withParameter(LootContextParams.CONTAINER, inventory)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(getBlockPos()))
                .create(LootContextParamSets.CONTAINER_PROCESS);

        var context = new LootContext.Builder(params).create(Optional.empty());
        int duration = ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime, context, 0);
        if (duration <= 0){
            return false;
        }
        var remainder = stack.getItem().getCraftingRemainder();
        inventory.removeItem(slot, 1);

        if (remainder != null) {
            if (inventory.getItem(slot).isEmpty()) {
                inventory.setItem(slot, remainder.create());
            }
            else {
                var pos = getBlockPos();
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), remainder.create());
            }
        }

        fuel = next;
        fuelTicks = duration;
        fuelDuration = duration;
        return true;
    }
    @Override
    public void preRemoveSideEffects(@NonNull BlockPos pos,@NonNull BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (!(getLevel() instanceof ServerLevel level)) {
            return;
        }

        for (ItemStack stack : inventory.takeDrops()) {
            Containers.dropItemStack(level,pos.getX(),pos.getY(),pos.getZ(),stack);
        }
    }

    @Override
    protected void saveAdditional(@NonNull ValueOutput output) {
        super.saveAdditional(output);
        output.store("inventory", FurnaceInventory.CODEC, inventory);
        output.putString("fuel", fuel.name());
        output.putInt("fuel_ticks", fuelTicks);
        output.putInt("fuel_duration", fuelDuration);
    }

    @Override
    protected void loadAdditional(@NonNull ValueInput input) {
        super.loadAdditional(input);

        inventory = input.read("inventory", FurnaceInventory.CODEC).orElseGet(FurnaceInventory::new);
        inventory.onChange(this::setChanged);

        fuel = switch (input.getStringOr("fuel", "NONE")) {
            case "BASIC" -> Fuel.BASIC;
            case "COAL" -> Fuel.COAL;
            case "LAVA" -> Fuel.LAVA;
            case "BLAZE" -> Fuel.BLAZE;
            default -> Fuel.NONE;
        };

        fuelTicks = fuel == Fuel.NONE? 0: Math.max(0, input.getIntOr("fuel_ticks", 0));
        fuelDuration = Math.max(fuelTicks, input.getIntOr("fuel_duration", fuelTicks));
    }
    public int fuelTicks() {
        return fuelTicks;
    }
    public int fuelLevel() {
        if (fuelTicks <= 0 || fuelDuration <= 0) {
            return 0;
        }
        return (int) Math.ceil(100.0 * fuelTicks / fuelDuration);
    }
}
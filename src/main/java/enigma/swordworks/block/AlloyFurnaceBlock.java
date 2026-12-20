package enigma.swordworks.block;

import enigma.swordworks.SwordWorks;
import enigma.swordworks.material.Fuel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.NonNull;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.core.component.DataComponents;

public final class AlloyFurnaceBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public AlloyFurnaceBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder){
        builder.add(FACING, LIT);
    }

    public BlockState getStateForPlacement(BlockPlaceContext context){
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public AlloyFurnaceEntity newBlockEntity(@NonNull BlockPos pos, @NonNull BlockState state) {
        return new AlloyFurnaceEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, @NonNull BlockState state, @NonNull BlockEntityType<T> type) {
        if (level.isClientSide() || type != SwordWorks.ALLOY_FURNACE_ENTITY) {
            return null;
        }
        return (world, pos, blockState, entity) -> {
            if (entity instanceof AlloyFurnaceEntity furnace) {
                furnace.tick();
            }
        };
    }

    @Override
    protected @NonNull InteractionResult useItemOn(@NonNull ItemStack stack, @NonNull BlockState state, @NonNull Level level, @NonNull BlockPos pos, @NonNull Player player, @NonNull InteractionHand hand, @NonNull BlockHitResult hit) {
        return useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    protected @NonNull InteractionResult useWithoutItem(@NonNull BlockState state, @NonNull Level level, @NonNull BlockPos pos, @NonNull Player player, @NonNull BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer&& level.getBlockEntity(pos) instanceof AlloyFurnaceEntity furnace) {
            serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new AlloyFurnaceMenu(id, inventory, furnace),Component.translatable("block.swordworks.alloy_furnace")));
        }

        return InteractionResult.SUCCESS;
    }

    public void animateTick(BlockState state, @NonNull Level level, @NonNull BlockPos pos, @NonNull RandomSource random){
        if(!state.getValue(LIT)){
            return;
        }
        Direction facing = state.getValue(FACING);
        double x = pos.getX()+0.5;
        double y = pos.getY();
        double z = pos.getZ()+0.5;
        if(random.nextDouble()<0.1){
            level.playLocalSound(x,y+0.5,z, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.8F, 0.85F+random.nextFloat()*0.2F, false);
        }
        if(random.nextDouble()<0.65 && level.isEmptyBlock(pos.above())){
            double smokeX = x + (random.nextDouble()-0.5)*0.35;
            double smokeZ = z + (random.nextDouble()-0.5)*0.35;
            level.addParticle(ParticleTypes.SMOKE, smokeX, y+1.08, smokeZ, 0.0, 0.035, 0.0);
        }
        if(random.nextDouble()<0.45){
            double offset = random.nextBoolean()? 0.125: -0.125;
            double flameX = x+facing.getStepX()*0.53+facing.getStepZ()*offset;
            double flameZ = z+facing.getStepZ()*0.53+facing.getStepX()*offset;
            level.addParticle(ParticleTypes.FLAME, flameX, y+0.22, flameZ, 0.0, 0.005, 0.0);
        }
    }

    public static Fuel fuelOf(ItemStack stack) {
        if (stack.isEmpty()){
            return Fuel.NONE;
        }
        if (stack.is(Items.LAVA_BUCKET)){
            return Fuel.LAVA;
        }
        if (stack.is(Items.BLAZE_ROD)){
            return Fuel.BLAZE;
        }
        if (stack.is(Items.COAL) || stack.is(Items.CHARCOAL)|| stack.is(Items.COAL_BLOCK)) {
            return Fuel.COAL;
        }

        return stack.has(DataComponents.COOKING_FUEL) ? Fuel.BASIC : Fuel.NONE;
    }
}
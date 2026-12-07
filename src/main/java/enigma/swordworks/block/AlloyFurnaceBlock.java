package enigma.swordworks.block;

import enigma.swordworks.SwordWorks;
import enigma.swordworks.material.Fuel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.NonNull;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.core.component.DataComponents;

public final class AlloyFurnaceBlock extends Block implements EntityBlock {
    public AlloyFurnaceBlock(Properties properties) {
        super(properties);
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
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer serverPlayer&& level.getBlockEntity(pos) instanceof AlloyFurnaceEntity furnace) {
            serverPlayer.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new AlloyFurnaceMenu(id, inventory, furnace),Component.translatable("block.swordworks.alloy_furnace")));
        }

        return InteractionResult.SUCCESS;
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
    @SuppressWarnings("unused")
    private static void message(Player player, String text) {
        player.sendOverlayMessage(Component.literal(text));
    }
}
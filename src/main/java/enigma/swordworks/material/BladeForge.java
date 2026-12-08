package enigma.swordworks.material;

import enigma.swordworks.SwordWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class BladeForge extends Block {
    public static BladeForge BLOCK;
    public static MenuType<ForgeMenu> MENU;

    private BladeForge(Properties properties) { super(properties); }

    static void register() {
        var id = SwordWorks.id("blade_forge");
        var blockKey = ResourceKey.create(Registries.BLOCK, id);
        var itemKey = ResourceKey.create(Registries.ITEM, id);
        BLOCK = Registry.register(BuiltInRegistries.BLOCK, blockKey,
                new BladeForge(Properties.of().strength(3).setId(blockKey)));
        Registry.register(BuiltInRegistries.ITEM, itemKey,
                new BlockItem(BLOCK, new Item.Properties().useBlockDescriptionPrefix().setId(itemKey)));
        MENU = Registry.register(BuiltInRegistries.MENU, id,
                new MenuType<>(ForgeMenu::new, FeatureFlagSet.of()));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level,
                                               BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server) {
            server.openMenu(new SimpleMenuProvider((id, inv, owner) ->
                    new ForgeMenu(id, inv, ContainerLevelAccess.create(level, pos)), getName()));
        }
        return InteractionResult.SUCCESS;
    }
}

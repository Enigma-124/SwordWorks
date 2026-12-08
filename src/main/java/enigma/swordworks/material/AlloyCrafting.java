package enigma.swordworks.material;

import com.mojang.serialization.MapCodec;
import enigma.swordworks.SwordWorks;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.NonNull;

public final class AlloyCrafting {
    public static final Item PIECE = item("alloy_piece", new Item.Properties());
    private static final Item SWORD = item("alloy_sword", new Item.Properties().sword(ToolMaterial.IRON, 3, -2.4F));

    private AlloyCrafting() {}

    private static Item item(String name, Item.Properties properties) {
        var key = ResourceKey.create(Registries.ITEM, SwordWorks.id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, new Item(properties.setId(key)));
    }

    public static void register() {
        Pieces.SERIALIZER = serializer(new Pieces());
        BladeForge.register();

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(tab -> tab.accept(BladeForge.BLOCK.asItem()));

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
                .register(tab -> {
                    Material bronze = new Material(
                            AlloyRegistry.BRONZE.composition(), 0.80, 1.0, "Bronze"
                    );
                    tab.accept(product(PIECE, 1, bronze, 1.0 / 6.0));});
    }

    private static <T extends CustomRecipe> RecipeSerializer<T> serializer(T recipe) {
        return Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, SwordWorks.id("cut_billet"), new RecipeSerializer<>(MapCodec.unit(recipe), StreamCodec.unit(recipe)));
    }

    private static ItemStack product(Item item, int count, Material alloy, double amount) {
        var stack = new ItemStack(item, count);
        var material = new Material(alloy.comp(), alloy.purity(), amount, alloy.name(), alloy.blazeShare());
        stack.set(AlloyBillet.ALLOY, material);
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(material.color()));
        stack.set(DataComponents.ITEM_NAME, Component.translatable(item == PIECE ? "item.swordworks.alloy_piece.named" : "item.swordworks.alloy_sword.named", material.name()));
        return stack;
    }

    private static final class Pieces extends CustomRecipe {
        private static RecipeSerializer<Pieces> SERIALIZER;

        @Override
        public boolean matches(CraftingInput input, @NonNull Level level) {
            if (input.ingredientCount() != 1){
                return false;
            }
            var billet = input.getItem(0);
            return billet.is(AlloyBillet.ITEM) && billet.get(AlloyBillet.ALLOY) != null;
        }

        @Override
        public @NonNull ItemStack assemble(CraftingInput input) {
            Material alloy = input.getItem(0).get(AlloyBillet.ALLOY);
            return (alloy == null) ? ItemStack.EMPTY : product(PIECE, 6, alloy, 1.0 / 6.0);
        }

        @Override
        public @NonNull RecipeSerializer<Pieces> getSerializer() {
            return SERIALIZER;
        }
    }

    public static ItemStack forge(Material alloy, long mask){
        var shape = BladeShape.measure(mask);
        if(shape == null){
            return ItemStack.EMPTY;
        }
        var sword = product(SWORD, 1, alloy, shape.cells()/6.0);
        double breadth = Math.min(1.0, 2.0*(shape.joints()-shape.cells()+1)/(shape.cells()-1));
        double length = Math.min(1.0, shape.span()/7.0);
        double curve = Math.min(1.0, shape.imbalance()/1.5); 
        double bulk = Math.min(1.0, (shape.cells()-2)/30.0);
        double damage = 0.05 + 0.97*alloy.hardness()+0.28*length+0.60*breadth;
        double speed = Math.clamp(1.90-0.028*alloy.density()-0.10*length - 0.30*breadth + 0.12*curve - 0.12*bulk, 0.85, 1.85);
        int durability = (int) Math.round(50 + alloy.toughness() * (36 + 0.7 * shape.cells() + shape.joints() * 0.8));
        var modifiers = sword.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
                .withModifierAdded(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, damage, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .withModifierAdded(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, speed - 4, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        sword.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers);
        sword.set(DataComponents.MAX_DAMAGE, durability);
        var flags = new java.util.ArrayList<Boolean>(64);
        for (int cell = 0; cell < 64; cell++){
            flags.add((mask & (1L << cell)) != 0);
        }
        sword.set(DataComponents.CUSTOM_MODEL_DATA, new net.minecraft.world.item.component.CustomModelData(java.util.List.of(), flags, java.util.List.of(), java.util.List.of()));
        return sword;
    }
}

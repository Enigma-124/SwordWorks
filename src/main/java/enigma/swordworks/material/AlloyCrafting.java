package enigma.swordworks.material;

import enigma.swordworks.SwordWorks;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class AlloyCrafting {
    public static final Item PIECE =item("alloy_piece", new Item.Properties());
    private static final Item SWORD =item("alloy_sword", new Item.Properties().sword(ToolMaterial.IRON, 3, -2.4F));

    private AlloyCrafting() {}

    private static Item item(String name, Item.Properties properties) {
        var key = ResourceKey.create(Registries.ITEM,SwordWorks.id(name));
        return Registry.register(BuiltInRegistries.ITEM,key,new Item(properties.setId(key)));
    }

    public static void register() {
        BladeForge.register();

        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(tab -> tab.accept(BladeForge.BLOCK.asItem()));
    }

    private static ItemStack product(Item item, int count,Material alloy, double amount) {
        ItemStack stack = new ItemStack(item, count);

        Material material = new Material(
                alloy.comp(),
                alloy.purity(),
                amount,
                alloy.name(),
                alloy.blazeShare()
        );

        stack.set(AlloyData.ALLOY, material);
        stack.set(DataComponents.DYED_COLOR,new DyedItemColor(material.color()));

        stack.set(
                DataComponents.ITEM_NAME,
                Component.translatable(
                        item == PIECE ? "item.swordworks.alloy_piece.named": "item.swordworks.alloy_sword.named",
                        material.name()
                )
        );

        return stack;
    }

    public static ItemStack pieces(Material alloy, int count) {
        ItemStack stack = product(PIECE, count, alloy, 1.0 / AlloyData.PIECES_PER_INGOT);

        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal(String.format(
                        Locale.ROOT,
                        "Purity: %.1f%%",
                        alloy.purity() * 100
                )),

                Component.literal(String.format(
                        Locale.ROOT,
                        "Hardness: %.2f",
                        alloy.hardness()
                )),

                Component.literal(String.format(
                        Locale.ROOT,
                        "Toughness: %.2f",
                        alloy.toughness()
                )),

                Component.literal(String.format(
                        Locale.ROOT,
                        "Density: %.2f",
                        alloy.density()
                ))
        )));

        return stack;
    }

    public static ItemStack forge(Material alloy, long mask) {
        var shape = BladeShape.measure(mask);

        if (shape == null) {
            return ItemStack.EMPTY;
        }

        var sword = product(SWORD, 1, alloy, shape.cells() / AlloyData.PIECES_PER_INGOT);

        double breadth = Math.clamp(2.0 * (shape.joints() - shape.cells() + 1) / (shape.cells() - 1), 0.0, 1.0);
        double length = Math.min(1.0, shape.span() / 7.0);
        double bulk = Math.min(1.0, (shape.cells() - 2) / 30.0);
        double imbalance = Math.min(1.0, shape.imbalance() / 2.0);
        int branches = Math.min(4, Math.max(0, shape.tips() - 1));

        double hardness = alloy.hardness();
        double toughness = alloy.toughness();
        double density = alloy.density();

        double cuttingPower = 0.67 * Math.min(hardness, 6.0) + 0.29 * Math.max(0.0, hardness - 6.0);
        double damage = 1.35 + cuttingPower + 0.65 * length + 1.00 * breadth - 0.15 * branches;
        double speed = Math.clamp(2.00 - 0.026 * density - 0.15 * length - 0.27 * breadth - 0.16 * bulk - 0.08 * imbalance - 0.04 * branches, 0.80, 1.90);
        double structure = 36 + 0.7 * shape.cells() + 0.8 * shape.joints();

        int durability = (int) Math.round(50 + toughness * structure * (1.0 - 0.06 * branches));

        var modifiers = sword.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).withModifierAdded(
            Attributes.ATTACK_DAMAGE,
            new AttributeModifier(
                    Item.BASE_ATTACK_DAMAGE_ID,
                    damage,
                    AttributeModifier.Operation.ADD_VALUE
            ),
            EquipmentSlotGroup.MAINHAND
        ).withModifierAdded(
            Attributes.ATTACK_SPEED,
            new AttributeModifier(
                    Item.BASE_ATTACK_SPEED_ID,
                    speed - 4,
                    AttributeModifier.Operation.ADD_VALUE
            ),
            EquipmentSlotGroup.MAINHAND);

        sword.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers);
        sword.set(DataComponents.MAX_DAMAGE, durability);
        var flags = new ArrayList<Boolean>(64);

        for (int cell = 0; cell < 64; cell++) {
            flags.add((mask & (1L << cell)) != 0);
        }
        sword.set(DataComponents.CUSTOM_MODEL_DATA,new CustomModelData(List.of(), flags, List.of(), List.of()));

        return sword;
    }
}
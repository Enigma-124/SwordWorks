package enigma.swordworks.material;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

public final class MaterialInputs {

    private MaterialInputs() {}

    public static MaterialType get(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }

        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();

        return switch (id) {
            case "minecraft:iron_ingot" -> MaterialRegistry.IRON;
            case "minecraft:copper_ingot" -> MaterialRegistry.COPPER;
            case "minecraft:gold_ingot" -> MaterialRegistry.GOLD;
            case "minecraft:diamond" -> MaterialRegistry.DIAMOND;
            case "minecraft:netherite_ingot" -> MaterialRegistry.NETHERITE;
            case "swordworks:carbon" -> MaterialRegistry.CARBON;
            case "swordworks:tin_ingot" -> MaterialRegistry.TIN;
            case "swordworks:zinc_ingot" -> MaterialRegistry.ZINC;
            default -> null;
        };
    }

    public static boolean accepts(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }

        if (stack.is(AlloyCrafting.PIECE)) {
            Material alloy = stack.get(AlloyData.ALLOY);
            return alloy != null && !alloy.comp().isEmpty();
        }

        return get(stack) != null;
    }

    public static void addStack(AlloyFurnace furnace, ItemStack stack) {
        int count = stack.getCount();

        if (stack.is(AlloyCrafting.PIECE)) {
            Material alloy = stack.get(AlloyData.ALLOY);
            furnace.addPieces(alloy, count);
        } else {
            furnace.add(get(stack), count);
        }
    }
}
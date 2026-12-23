package enigma.swordworks.material;

import java.util.List;
import java.util.Map;

public final class AlloyRegistry {
    public static final AlloyType BRONZE = new AlloyType("bronze", "Bronze", Map.of(MaterialRegistry.COPPER, 0.90, MaterialRegistry.TIN, 0.10));
    public static final AlloyType BRASS = new AlloyType("brass", "Brass", Map.of(MaterialRegistry.COPPER, 0.70, MaterialRegistry.ZINC, 0.30));
    public static final AlloyType STEEL = new AlloyType("steel", "Steel", Map.of(MaterialRegistry.IRON, 0.98, MaterialRegistry.CARBON, 0.02));

    private static final double TOLERANCE = 0.01;
    private static final List<AlloyType> ALLOYS = List.of(BRONZE, BRASS, STEEL);

    private AlloyRegistry() {}

    public static AlloyType find(Map<MaterialType, Double> composition) {
        for (AlloyType alloy : ALLOYS) {
            if (matches(alloy.composition(), composition)) {
                return alloy;
            }
        }
        return null;
    }

    private static boolean matches(Map<MaterialType, Double> recipe, Map<MaterialType, Double> composition) {
        if (!recipe.keySet().equals(composition.keySet())) {
            return false;
        }

        for (var ingredient : recipe.entrySet()) {
            double actual = composition.get(ingredient.getKey());
            if (actual < ingredient.getValue() - TOLERANCE || actual > ingredient.getValue() + TOLERANCE) {
                return false;
            }
        }
        return true;
    }
}

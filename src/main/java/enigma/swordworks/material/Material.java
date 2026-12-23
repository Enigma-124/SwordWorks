package enigma.swordworks.material;

import java.util.Map;
import java.util.function.ToDoubleFunction;

public record Material(Map<MaterialType, Double> comp, double purity, double amount, String name, double blazeShare) {
    public static final double MAX_BLAZE_BONUS = 0.10;

    private static final double MAX_ALLOY_BONUS = 0.20;
    private static final double FULL_SHARE = 0.25;
    private static final double FULL_MIX = 0.20;

    public Material(Map<MaterialType, Double> comp, double purity, double amount, String name) {
        this(comp, purity, amount, name, 0.0);
    }

    public Material {
        comp = Map.copyOf(comp);
        if (!Double.isFinite(purity) || purity < 0 || purity > 1) {
            throw new IllegalArgumentException("Purity must be between 0 and 1");
        }
        if (!Double.isFinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Batch amount must be positive and finite");
        }
        if (!Double.isFinite(blazeShare) || blazeShare < 0 || blazeShare > 1) {
            throw new IllegalArgumentException("Blaze share must be between 0 and 1");
        }
    }

    public AlloyType alloyType() {
        return AlloyRegistry.find(comp);
    }

    public String name() {
        AlloyType known = alloyType();

        if (known != null) {
            return known.name();
        }

        if (comp.size() == 1) {
            return comp.keySet().iterator().next().name();
        }

        return name;
    }

    public int color(){
        double red = 0, green = 0, blue =0;
        for(var entry : comp.entrySet()){
            int rgb = entry.getKey().color();
            double share = entry.getValue();
            red += ((rgb>>16)&255)*share;
            green += ((rgb>>8)&255)*share;
            blue += (rgb&255)*share;
        }
        return ((int)Math.round(red)<<16 | (int)Math.round(green)<<8 | (int)Math.round(blue));
    }

    public double hardness() {
        return alloyStat(MaterialType::hardness);
    }

    public double density() {
        return weightedAverage(MaterialType::density);
    }

    public double toughness() {
        return alloyStat(MaterialType::toughness);
    }

    private double alloyStat(ToDoubleFunction<MaterialType> property) {
        double average = weightedAverage(property);
        double base = average;
        double largestShare = 0.0;

        for (var entry : comp.entrySet()) {
            double share = entry.getValue();
            double value = property.applyAsDouble(entry.getKey());

            double contribution = Math.min(1.0, share / FULL_SHARE);
            double candidate = average + (value - average) * contribution;

            base = Math.max(base, candidate);
            largestShare = Math.max(largestShare, share);
        }

        double secondaryShare = 1.0 - largestShare;
        double mixing = Math.clamp(secondaryShare / FULL_SHARE, 0.0, 1.0);
        double bonus =1.0+ MAX_ALLOY_BONUS * mixing;

        return base * bonus * statMultiplier();
    }

    private double statMultiplier() {
        return purity * (1.0 + MAX_BLAZE_BONUS * blazeShare);
    }

    private double weightedAverage(ToDoubleFunction<MaterialType> property) {
        double result = 0.0;

        for (var entry : comp.entrySet()) {
            result += property.applyAsDouble(entry.getKey()) * entry.getValue();
        }

        return result;
    }
}
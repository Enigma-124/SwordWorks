package enigma.swordworks.material;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;
import java.math.MathContext;

public final class AlloyFurnace {
    private final Map<MaterialType, BigDecimal> input = new LinkedHashMap<>();
    private double amount;
    private double qualityLoss;
    private int blazeTicks;
    private int ticks;
    private int requiredTicks;
    private boolean running;
    private static final Codec<BigDecimal> QUANTITY = Codec.STRING.comapFlatMap(text -> {
        try {
            BigDecimal value = new BigDecimal(text);
            if (value.signum() > 0) {
                return DataResult.success(value);
            }
        } catch (NumberFormatException ignored) {}
        return DataResult.error(() -> "Invalid Furnace quantity: " + text);
    }, BigDecimal::toString);

    public static final Codec<AlloyFurnace> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.unboundedMap(MaterialRegistry.TYPE_CODEC, QUANTITY).fieldOf("input").forGetter(f -> f.input),
                    Codec.DOUBLE.fieldOf("amount").forGetter(f -> f.amount),
                    Codec.DOUBLE.optionalFieldOf("quality_loss", 0.0).forGetter(f -> f.qualityLoss),
                    Codec.INT.optionalFieldOf("blaze_ticks", 0).forGetter(f -> f.blazeTicks),
                    Codec.INT.fieldOf("ticks").forGetter(f -> f.ticks),
                    Codec.INT.fieldOf("required_ticks").forGetter(f -> f.requiredTicks),
                    Codec.BOOL.fieldOf("running").forGetter(f -> f.running)
            ).apply(instance, AlloyFurnace::restore));

    private static AlloyFurnace restore(Map<MaterialType, BigDecimal> input, double amount, double qualityLoss, int blazeTicks, int ticks, int requiredTicks, boolean running) {
        var furnace = new AlloyFurnace();
        furnace.input.putAll(input);
        furnace.amount = amount;
        furnace.qualityLoss = qualityLoss;
        furnace.blazeTicks = blazeTicks;
        furnace.ticks = ticks;
        furnace.requiredTicks = requiredTicks;
        furnace.running = running;
        return furnace;
    }

    public void add(MaterialType type, double amount) {
        if (running) {
            throw new IllegalStateException("Furnace is running");
        }
        Objects.requireNonNull(type, "Material Type is required");
        double total = this.amount + amount;

        if (amount <= 0 || !Double.isFinite(total)) {
            throw new IllegalArgumentException("Amount must be positive");
        }

        input.merge(type, BigDecimal.valueOf(amount), BigDecimal::add);
        this.amount = total;
    }

    public void addPieces(Material alloy, int count) {
        if (running || count <= 0) {
            throw new IllegalStateException("Cannot add pieces to this batch");
        }

        BigDecimal units = BigDecimal.valueOf(count).divide(BigDecimal.valueOf(AlloyData.PIECES_PER_INGOT),MathContext.DECIMAL128);

        for (var entry : alloy.comp().entrySet()) {
            BigDecimal fraction = BigDecimal.valueOf(entry.getValue());
            input.merge(entry.getKey(),fraction.multiply(units),BigDecimal::add);
        }
        amount += count / AlloyData.PIECES_PER_INGOT;
    }

    public boolean canStart() {
        return !running && !input.isEmpty();
    }

    public boolean isReady() {
        return running && ticks >= requiredTicks;
    }

    public boolean isRunning() {
        return running;
    }

    public double amount() {
        return amount;
    }

    public void start(int requiredTicks) {
        if (!canStart() || requiredTicks <= 0) {
            throw new IllegalStateException("Invalid furnace input");
        }

        this.requiredTicks = requiredTicks;
        qualityLoss = 0.0;
        running = true;
    }

    public boolean tick(Fuel fuel) {
        if (!running || fuel == Fuel.NONE || ticks >= requiredTicks) {
            return false;
        }

        qualityLoss += 1.0 - fuel.quality;
        if (fuel == Fuel.BLAZE) {
            blazeTicks++;
        }

        ticks++;
        return true;
    }

    public int processingTime() {
        return Math.max(1, (int) Math.ceil(amount * 200.0));
    }   

    public double purity() {
        if (requiredTicks <= 0) {
            return 0.80;
        }
        int processed = Math.min(ticks, requiredTicks);
        double gain = (0.20 * processed - qualityLoss)/ requiredTicks;

        return Math.round(Math.clamp(0.80 + gain, 0.80, 1.0) * 1000.0) / 1000.0;
    }

    public double progress(){
        if(requiredTicks == 0){
            return 0.0;
        }
        return Math.min(1.0, ticks/(double)requiredTicks);
    }

    public Material finish() {
        if (!isReady()) {
            throw new IllegalStateException("Alloy has not been processed");
        }

        double purity = purity();
        double blazeShare = Math.round(blazeTicks * 1000.0 / requiredTicks) / 1000.0;

        Map<MaterialType, Double> comp = new LinkedHashMap<>();

        BigDecimal total = input.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        for (var entry : input.entrySet()) {
            comp.put(entry.getKey(),entry.getValue().divide(total, MathContext.DECIMAL128).doubleValue());
        }

        Material result = new Material(comp, purity, amount, alloyName(), blazeShare);
        reset();
        return result;
    }

    private void reset() {
        input.clear();
        amount = 0.0;
        qualityLoss = 0.0;
        blazeTicks = 0;
        ticks = 0;
        requiredTicks = 0;
        running = false;
    }

    public String alloyName() {
        if (input.isEmpty()){
            return "";
        }

        int scale = 0;

        for (BigDecimal value : input.values()) {
            scale = Math.max(scale, value.stripTrailingZeros().scale());
        }

        var units = new LinkedHashMap<MaterialType, BigInteger>();
        var divisor = BigInteger.ZERO;

        for (var entry : input.entrySet()) {
            var count = entry.getValue().movePointRight(scale).toBigIntegerExact();
            units.put(entry.getKey(), count);
            divisor = divisor.gcd(count);
        }

        var sorted = units.entrySet().stream()
                .sorted(Map.Entry.<MaterialType, BigInteger>comparingByValue().reversed()
                        .thenComparing(entry -> entry.getKey().id())).toList();

        var name = new StringJoiner(" ");
        final BigInteger commonDivisor = divisor;
        boolean usePercentages = sorted.stream().anyMatch(entry ->
                entry.getValue().divide(commonDivisor).compareTo(BigInteger.valueOf(999)) > 0
        );

        for (var entry : sorted) {
            String symbol = entry.getKey().symbol();

            if (usePercentages) {
                double percent = input.get(entry.getKey()).doubleValue() * 100.0 / amount;
                name.add(String.format(java.util.Locale.ROOT, "%.2f%%%s", percent, symbol));
            } 
            else {
                name.add(entry.getValue().divide(commonDivisor) + symbol);
            }
        }
        return name.toString();
    }
}
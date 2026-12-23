package enigma.swordworks.material;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import java.util.LinkedHashMap;
import java.util.Map;

public final class MaterialRegistry {
    private static final Map<String, MaterialType> TYPES = new LinkedHashMap<>();

    public static final MaterialType IRON     = add("iron", "Iron", 5.0, 7.87, 5.0);
    public static final MaterialType COPPER   = add("copper", "Copper", 4.0, 8.96, 3.80);
    public static final MaterialType GOLD     = add("gold", "Gold", 3.0, 19.32, 0.64);
    public static final MaterialType TIN      = add("tin", "Tin", 1.5, 7.31, 2.0);
    public static final MaterialType ZINC     = add("zinc", "Zinc", 2.5, 7.14, 3.0);
    public static final MaterialType CARBON   = add("carbon", "Carbon", 2.0, 2.26, 2.0);
    public static final MaterialType DIAMOND  = add("diamond", "Diamond", 6.0, 3.51, 31.22);
    public static final MaterialType NETHERITE = add("netherite", "Netherite", 7.0, 8.0, 40.62);

    private MaterialRegistry() {}
    private static MaterialType add(String id, String name, double hardness, double density, double toughness) {
        return register(new MaterialType(id, name, hardness, density, toughness));
    }
    public static MaterialType get(String id) {
        return TYPES.get(id);
    }
    public static MaterialType register(MaterialType type) {
        TYPES.put(type.id(), type);
        return type;
    }
    public static final Codec<MaterialType> TYPE_CODEC = Codec.STRING.comapFlatMap(
            id -> {
                MaterialType type  = MaterialRegistry.get(id);
                return type == null ? DataResult.error(() -> "Unknown SwordWorks material: " + id) : DataResult.success(type);
            }, MaterialType::id);
}

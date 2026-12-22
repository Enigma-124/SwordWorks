package enigma.swordworks.material;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import enigma.swordworks.SwordWorks;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class AlloyData {
    public static final double PIECES_PER_INGOT = 4.5;

    private static final Codec<Material> MATERIAL_CODEC =RecordCodecBuilder.create(instance -> instance.group(
                Codec.unboundedMap(
                        MaterialRegistry.TYPE_CODEC,
                        Codec.doubleRange(0.0, 1.0)
                ).fieldOf("composition").forGetter(Material::comp),
                Codec.doubleRange(0.0, 1.0).fieldOf("purity").forGetter(Material::purity),
                Codec.DOUBLE.fieldOf("amount").forGetter(Material::amount),
                Codec.STRING.optionalFieldOf("name", "Alloy").forGetter(Material::name),
                Codec.doubleRange(0.0, 1.0).optionalFieldOf("blaze_share", 0.0).forGetter(Material::blazeShare)
            ).apply(instance, Material::new));

    public static final DataComponentType<Material> ALLOY = Registry.register(
                    BuiltInRegistries.DATA_COMPONENT_TYPE,
                    SwordWorks.id("alloy"),
                    DataComponentType.<Material>builder().persistent(MATERIAL_CODEC).build());

    private AlloyData() {}

    public static void register(){}

    public static int pieceCount(double amount) {
        long halfPieces = Math.round(amount * PIECES_PER_INGOT * 2);
        return Math.toIntExact(halfPieces / 2);
    }
}
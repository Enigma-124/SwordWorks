package enigma.swordworks.material;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import enigma.swordworks.SwordWorks;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ItemLore;
import org.jspecify.annotations.NonNull;
import java.util.List;
import java.util.Locale;

public final class AlloyBillet extends Item {

    private static final Codec<Material> MATERIAL_CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    Codec.unboundedMap(MaterialRegistry.TYPE_CODEC, Codec.doubleRange(0.0, 1.0)).fieldOf("composition").forGetter(Material::comp),
                    Codec.doubleRange(0.0, 1.0).fieldOf("purity").forGetter(Material::purity),
                    Codec.DOUBLE.fieldOf("amount").forGetter(Material::amount),
                    Codec.STRING.optionalFieldOf("name", "Alloy").forGetter(Material::name),
                    Codec.doubleRange(0.0, 1.0).optionalFieldOf("blaze_share", 0.0).forGetter(Material::blazeShare)
            ).apply(instance, Material::new));

    public static final DataComponentType<Material> ALLOY = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE,
            SwordWorks.id("alloy"),
            DataComponentType.<Material>builder().persistent(MATERIAL_CODEC).build()
    );

    private static final ResourceKey<Item> KEY = ResourceKey.create(Registries.ITEM, SwordWorks.id("alloy_billet"));

    public static final AlloyBillet ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            KEY,
            new AlloyBillet(new Item.Properties().setId(KEY).stacksTo(64))
    );

    private AlloyBillet(Item.Properties properties){
        super(properties);
    }

    public ItemStack cast(Material batch){
        ItemStack stack = new ItemStack(ITEM);
        stack.set(ALLOY, batch);
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(batch.color()));
        stack.set(DataComponents.LORE, new ItemLore(List.of(
                Component.literal(String.format(Locale.ROOT, "Hardness: %.2f", batch.hardness())),
                Component.literal(String.format(Locale.ROOT, "Toughness: %.2f", batch.toughness())),
                Component.literal(String.format(Locale.ROOT, "Density: %.2f", batch.density()))
        )));
        return stack;
    }


    @Override
    public @NonNull Component getName(ItemStack stack){
        Material batch = stack.get(ALLOY);
        if(batch == null){
            return super.getName(stack);
        }
        String purity = String.format(Locale.ROOT, "%.1f", batch.purity()*100);
        return Component.translatable("item.swordworks.alloy_billet.named", batch.name(), purity);
    }
}

package enigma.swordworks.client;

import java.util.List;

import org.joml.Matrix4f;

import enigma.swordworks.SwordWorks;
import enigma.swordworks.material.BladeShape;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.renderer.item.CompositeModel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomModelData;

public class BladeRenderer {
    private static final int LEFT = 0;
    private static final int MIDDLE = 1;
    private static final int RIGHT = 2;
    private static final int THIN = 3;
    private static final int TIP = 4;

    private static int texture(List<Boolean> cells, int i){
        int x = i%8;
        int y = i/8;

        boolean left = x > 0 && cells.get(i-1);
        boolean right = x < 7 && cells.get(i+1);
        boolean above = y > 0 && cells.get(i-8);

        if(left && right){
            return MIDDLE;
        }
        if(right){
            return LEFT;
        }
        if(left){
            return RIGHT;
        }
        if(!above && i!=BladeShape.ROOT){
            return TIP;
        }
        return THIN;
    }

    public static void register(){
        ModelLoadingPlugin.register(plugin -> plugin.modifyItemModelAfterBake().register((model, context) -> {
            if(!context.itemId().equals(SwordWorks.id("alloy_sword"))){
                return model;
            }
            if(!(context.sourceModel() instanceof CompositeModel.Unbaked source) || source.models().size() != 6){
                return model;
            }

            var parts = source.models();
            var baker = context.bakingContext();

            ItemModel handle = parts.getFirst().bake(baker, context.transformation());
            ItemModel[][] blades = new ItemModel[64][5];

            for (int i = 0; i < 64; i++) {
                int column = i % 8;
                int row = i / 8;

                float x = (column - 3) * 0.09375f;
                float y = (7 - row) * 0.09375f;

                var transform = new Matrix4f(context.transformation());
                transform.translate(x, y, 0);
                for(int j = 0;j<5;j++){
                    blades[i][j] = parts.get(j+1).bake(baker, transform);
                }
            }

            return (output, stack, resolver, display, level, owner, seed) -> {
                handle.update(output, stack, resolver, display, level, owner, seed);

                var data = stack.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.EMPTY);
                var cells = data.flags();

                if(cells.size() < 64){
                    return ;
                }
                output.appendModelIdentityElement(cells);

                for(int i =0 ;i < 64;i++){
                    if(!cells.get(i)){
                        continue;
                    }
                    int type = texture(cells, i);
                    blades[i][type].update(output, stack, resolver, display, level, owner, seed);
                }
            };
        }));
    }
}

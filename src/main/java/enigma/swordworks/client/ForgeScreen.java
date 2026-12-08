package enigma.swordworks.client;

import enigma.swordworks.material.BladeShape;
import enigma.swordworks.material.ForgeMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.NonNull;

public final class ForgeScreen extends AbstractContainerScreen<ForgeMenu> {
    private Button forge;

    public ForgeScreen(ForgeMenu menu, Inventory inventory, Component title){
        super(menu, inventory, title, 320, 190);
        inventoryLabelX = 154;
        inventoryLabelY = 86;
    }

    @Override
    protected void init(){
        super.init();
        forge = addRenderableWidget(Button.builder(Component.literal("Forge"), b -> {
            if(minecraft.gameMode != null){
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
            }
        }).bounds(leftPos+154, topPos+26, 65, 18).build());
        forge.active = menu.canForge();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        forge.active = menu.canForge();
    }


    public void extractBackground(@NonNull GuiGraphicsExtractor g, int mx, int my, float dt){
        super.extractBackground(g, mx, my, dt);
        int x = leftPos, y = topPos;
        g.fill(x, y, x+imageWidth, y+imageHeight, 0xffc7bfb3);
        for(var s : menu.slots){
            int sx = x+s.x, sy = y+s.y;
            g.fill(sx-1, sy-1, sx+17,sy+17, 0xffeae2d6);
            g.fill(sx-1, sy-1, sx+16, sy+16, (s == menu.getSlot(BladeShape.ROOT)) ? 0xff97642e : 0xff736e67);
            g.text(font, "stick", x+83, y+170,0xff302a25, false);
            g.text(font, "join pieces edge to edge", x+154, y+54, 0xff302a25, false);
            g.text(font, "Start above the stick", x+154, y+66, 0xff302a25, false);
        }
    }
}

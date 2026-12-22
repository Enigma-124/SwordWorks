package enigma.swordworks.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

final class WorkshopGui {

    static final int TEXT = 0xFFE9DCC6;
    static final int MUTED = 0xFFBBAF9D;
    static final int OUTLINE = 0xFF17181C;
    static final int IRON = 0xFF35383E;
    static final int IRON_LIGHT = 0xFF484C53;
    static final int IRON_DARK = 0xFF24262B;
    static final int BRONZE = 0xFFA56A3D;
    static final int BRONZE_LIGHT = 0xFFD89B60;
    static final int BRONZE_DARK = 0xFF684126;

    private WorkshopGui() {}

    static void panel(GuiGraphicsExtractor g, int x, int y, int width, int height) {
        g.fill(x, y, x + width, y + height, 0xFF202226);
        g.fill(x, y, x + width - 2, y + height - 2, 0xFF50545A);
        g.fill(x + 2, y + 2, x + width - 2, y + height - 2, IRON);
    }

    static void slot(GuiGraphicsExtractor g, int x, int y) {
        slot(g, x, y, 16);
    }

    static void slot(GuiGraphicsExtractor g, int x, int y, int size) {
        g.fill(x - 1, y - 1, x + size + 1, y + size + 1, 0xFF777B80);
        g.fill(x - 1, y - 1, x + size, y + size, OUTLINE);
        g.fill(x, y, x + size, y + size, 0xFF50545A);
    }

    static void divider(GuiGraphicsExtractor g, int x, int y, int width) {
        g.fill(x, y, x + width, y + 1, OUTLINE);
        g.fill(x, y + 1, x + width, y + 2, IRON_LIGHT);
    }
}
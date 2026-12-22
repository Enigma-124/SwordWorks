package enigma.swordworks.client;

import enigma.swordworks.block.AlloyFurnaceMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.NonNull;

public final class AlloyFurnaceScreen extends AbstractContainerScreen<AlloyFurnaceMenu> {

    private Button start;

    public AlloyFurnaceScreen(AlloyFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 198);
        inventoryLabelY = 104;
    }

    @Override
    protected void init() {
        super.init();

        start = addRenderableWidget(
                Button.builder(Component.literal("Start"), button -> {
                    if (minecraft.gameMode != null) {
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, AlloyFurnaceMenu.START);
                    }
                }).bounds(leftPos + 120, topPos + 73, 48, 18).build()
        );
        start.active = menu.canPress(AlloyFurnaceMenu.START);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        start.active = menu.canPress(AlloyFurnaceMenu.START);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        g.text(font, getTitle(), 8, 7, WorkshopGui.TEXT, false);
        g.text(font, Component.translatable("container.inventory"), 8, 104, WorkshopGui.TEXT, false);
    }

    @Override
    public void extractBackground(@NonNull GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractBackground(g, mouseX, mouseY, delta);
        int x = leftPos;
        int y = topPos;
        WorkshopGui.panel(g, x, y, imageWidth, imageHeight);
        WorkshopGui.divider(g, x + 7, y + 96, 162);

        drawPipes(g, x, y);
        drawProgress(g, x, y);
        drawFlame(g, x, y);

        for (var slot : menu.slots) {
            WorkshopGui.slot(g, x + slot.x, y + slot.y);
        }
    }

    private void drawPipes(GuiGraphicsExtractor g, int x, int y) {
        int dark = WorkshopGui.BRONZE_DARK;
        int light = WorkshopGui.BRONZE_LIGHT;
        int bronze = WorkshopGui.BRONZE;

        for (int row = 28; row <= 72; row += 22) {
            g.fill(x + 27, y + row - 3, x + 53, y + row + 4, dark);
            g.fill(x + 27, y + row - 2, x + 53, y + row + 3, bronze);
            g.fill(x + 27, y + row - 2, x + 53, y + row - 1, light);
        }

        g.fill(x + 47, y + 25, x + 54, y + 76, dark);
        g.fill(x + 48, y + 26, x + 53, y + 75, bronze);
        g.fill(x + 48, y + 26, x + 49, y + 75, light);
        g.fill(x + 53, y + 47, x + 64, y + 54, dark);
        g.fill(x + 53, y + 48, x + 64, y + 53, bronze);
        g.fill(x + 53, y + 48, x + 64, y + 49, light);
    }

    private void drawProgress(GuiGraphicsExtractor g, int x, int y) {
        int arrowX = x + 62;
        int arrowY = y + 50;

        int width = 79;
        int filled = width * menu.progress() / 100;

        for (int i = 0; i < width; i++) {
            int column = arrowX + i;
            int height = i < 61 ? 5 : width - i;
            int top = arrowY - height;
            int bottom = arrowY + height;
            g.fill(column, top, column + 1, bottom + 1, WorkshopGui.OUTLINE);

            if (i >= filled) {
                g.fill(column, top + 1, column + 1, bottom, WorkshopGui.IRON_DARK);
                continue;
            }

            g.fill(column, top + 1, column + 1, bottom, 0xFFFF922B);

            if (height >= 3) {
                g.fill(column, top + 1, column + 1, top + 3, 0xFFFFC55C);
                g.fill(column, bottom - 2, column + 1, bottom, 0xFFDC641A);
            }
        }
    }

    private void drawFlame(GuiGraphicsExtractor g, int x, int y) {
        int fuel = menu.fuelLevel();
        int fx = x + 101;
        int fy = y + 71;
        int flicker = fuel > 0 ? (int) ((System.nanoTime() / 150_000_000L) % 3) : 0;
        int height = 12 + flicker;
        int filled = (int) Math.ceil(height * fuel / 100.0);

        for (int row = 0; row < height; row++) {
            int width;
            if (row < 5) {
                width = 4;
            }
            else if (row < 8) {
                width = 3;
            }
            else if (row < 10) {
                width = 2;
            }
            else {
                width = 1;
            }

            int py = fy - row;
            int shift = row >= 8 ? 1 : 0;
            int outer = row < filled ? 0xFFDC5017 : 0xFF68686A;

            g.fill(fx - width + shift, py, fx + width + shift, py + 1, outer);

            if (row < 7) {
                int middle = row < filled ? 0xFFFF9627 : 0xFF818185;
                int innerWidth = row < 4 ? 3 : 1;
                g.fill(fx - innerWidth, py, fx + innerWidth, py + 1, middle);
            }

            if (row < 3) {
                int inner = row < filled ? 0xFFFFE38A : 0xFFAAAAAD;
                g.fill(fx - 1, py, fx + 1, py + 1, inner);
            }
        }
    }
}
package enigma.swordworks.client;

import enigma.swordworks.material.AlloyCrafting;
import enigma.swordworks.material.BladeShape;
import enigma.swordworks.material.ForgeMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import org.jspecify.annotations.NonNull;

import java.util.Locale;

public final class ForgeScreen extends AbstractContainerScreen<ForgeMenu> {
    private Button forge;
    private ItemStack preview = ItemStack.EMPTY;
    private final ItemStack ghostStick = new ItemStack(Items.STICK);
    private final ItemStack ghostPiece = new ItemStack(AlloyCrafting.PIECE);
    private String damage = "";
    private String speed = "";
    private String durability = "";

    public ForgeScreen(ForgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 320, 190);
        inventoryLabelX = 154;
        inventoryLabelY = 86;
    }

    @Override
    protected void init() {
        super.init();
        forge = addRenderableWidget(
                Button.builder(Component.literal("Forge"), button -> {
                    if (minecraft.gameMode != null) {
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
                    }
                }).bounds(leftPos + 154, topPos + 26, 65, 18).build());
        updatePreview();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updatePreview();
    }

    private void updatePreview() {
        forge.active = menu.canForge();
        ItemStack next = menu.preview();
        if (next == preview) {
            return;
        }
        preview = next;
        if (preview.isEmpty()) {
            return;
        }

        double attackDamage = 1.0;
        double attackSpeed = 4.0;
        var modifiers = preview.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);

        for (var entry : modifiers.modifiers()) {
            var modifier = entry.modifier();
            if (modifier.id().equals(Item.BASE_ATTACK_DAMAGE_ID)) {
                attackDamage += modifier.amount();
            }
            if (modifier.id().equals(Item.BASE_ATTACK_SPEED_ID)) {
                attackSpeed += modifier.amount();
            }
        }

        damage = String.format(Locale.ROOT, "%.2f", attackDamage);
        speed = String.format(Locale.ROOT, "%.2f", attackSpeed);
        durability = Integer.toString(preview.getMaxDamage());
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        g.text(font, getTitle(), 7, 7, WorkshopGui.TEXT, false);
        g.text(font, Component.translatable("container.inventory"), 154, 86, WorkshopGui.TEXT, false);
        g.text(font, "Handle", 82, 170, WorkshopGui.MUTED, false);

        if (preview.isEmpty()) {
            g.text(font, "Start above handle", 154, 51, WorkshopGui.MUTED, false);
            g.text(font, "Join at the edges", 154, 64, WorkshopGui.MUTED, false);
            return;
        }
        drawStat(g, "Damage", damage, 48, 0xFFFFAA85);
        drawStat(g, "Speed", speed, 59, 0xFF91D5FF);
        drawStat(g, "Durability", durability, 70, 0xFFAAE89C);
    }

    private void drawStat(GuiGraphicsExtractor g, String label, String value, int y, int color) {
        g.text(font, label, 154, y, WorkshopGui.TEXT, false);
        g.text(font, value, 250 - font.width(value), y, color, false);
    }

    @Override public void extractBackground(@NonNull GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractBackground(g, mouseX, mouseY, delta);
        int x = leftPos;
        int y = topPos;
        WorkshopGui.panel(g, x, y, imageWidth, imageHeight);
        WorkshopGui.divider(g, x + 153, y + 80, 161);
        drawPreview(g, x, y);
        for (var slot : menu.slots) {
            WorkshopGui.slot(g, x + slot.x, y + slot.y);
        }
        drawGhost(g, BladeShape.ROOT, ghostPiece);
        drawGhost(g, 64, ghostStick);
    }

    private void drawGhost(GuiGraphicsExtractor g, int index, ItemStack item) {
        var slot = menu.getSlot(index);
        if (slot.hasItem()) {
            return;
        }
        int x = leftPos + slot.x;
        int y = topPos + slot.y;
        g.item(item, x, y);
        g.fill(x, y, x + 16, y + 16, 0xBB50545A);
    }

    private void drawPreview(GuiGraphicsExtractor g, int x, int y) {
        int px = x + 263;
        int py = y + 21;
        WorkshopGui.slot(g, px, py, 48);
        if (preview.isEmpty()) {
            return;
        }

        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(px, py);
        pose.scale(3.0F, 3.0F);
        g.item(preview, 0, 0);
        pose.popMatrix();
    }
}
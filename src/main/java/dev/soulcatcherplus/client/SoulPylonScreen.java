// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Checkbox;
import dev.soulcatcherplus.item.SoulCage;
import dev.soulcatcherplus.pylon.SoulPylonContainer;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.network.chat.Component;

/** Compact stone-and-gold inventory, with the same palette as the collection screen. */
public final class SoulPylonScreen extends AbstractContainerScreen<SoulPylonContainer> {
    private ChainCheckbox chain;
    private static final int PANEL = 0xFF101E27, INNER = 0xFF0A141C, EDGE = 0xFF324A50;
    private static final int GOLD = 0xFFC5AF77, MUTED = 0xFF8DA6A6, CYAN = 0xFF7CE4D7;

    public SoulPylonScreen(SoulPylonContainer menu, Inventory player, Component title) {
        super(menu, player, title);
        imageWidth = 230;
        imageHeight = 207;
        inventoryLabelX = 34;
        inventoryLabelY = 109;
    }

    @Override protected void init() {
        super.init();
        Component label = text("show_chain");
        int width = ChainCheckbox.SIZE + ChainCheckbox.GAP + font.width(label);
        chain = addRenderableWidget(new ChainCheckbox(leftPos + (imageWidth - width) / 2, topPos + 70, width, label));
        chain.sync();
    }
    @Override protected void containerTick() {
        super.containerTick();
        chain.sync();
    }

    private final class ChainCheckbox extends Checkbox {
        private static final int SIZE = 11, GAP = 5;

        ChainCheckbox(int x, int y, int width, Component label) {
            super(x, y, width, 14, label, true);
        }
        @Override public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int x = getX(), y = getY() + 1;
            boolean highlighted = active && isHoveredOrFocused();
            graphics.fill(x, y, x + SIZE, y + SIZE, highlighted ? GOLD : EDGE);
            graphics.fill(x + 1, y + 1, x + SIZE - 1, y + SIZE - 1, INNER);
            if (selected()) {
                int ink = active ? CYAN : MUTED;
                for (int i = 0; i < 3; i++)
                    graphics.fill(x + 2 + i, y + 5 + i, x + 3 + i, y + 7 + i, ink);
                for (int i = 1; i <= 4; i++)
                    graphics.fill(x + 4 + i, y + 7 - i, x + 5 + i, y + 9 - i, ink);
            }
            graphics.drawString(font, getMessage(), x + SIZE + GAP, y + 2, highlighted ? GOLD : MUTED, false);
        }
        @Override public void onPress() {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, SoulPylonContainer.TOGGLE_CHAIN);
        }
        void sync() {
            active = !minecraft.player.isSpectator();
            // Only the server-confirmed menu state changes the checkmark.
            boolean visibleChain = !menu.chainHidden();
            if (selected() != visibleChain) super.onPress();
        }
    }

    @Override public void render(GuiGraphics pose, int mouseX, int mouseY, float partialTick) {
        renderBackground(pose);
        super.render(pose, mouseX, mouseY, partialTick);
        renderTooltip(pose, mouseX, mouseY);
    }
    @Override protected void renderBg(GuiGraphics pose, float partialTick, int mouseX, int mouseY) {
        pose.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, EDGE);
        pose.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, PANEL);
        for (int x : new int[]{leftPos, leftPos + imageWidth - 10}) {
            pose.fill(x, topPos, x + 10, topPos + 2, GOLD);
            pose.fill(x, topPos + imageHeight - 2, x + 10, topPos + imageHeight, GOLD);
        }
        pose.fill(leftPos + 16, topPos + 26, leftPos + imageWidth - 16, topPos + 27, EDGE);
        slot(pose, SoulPylonContainer.CAGE_X, SoulPylonContainer.CONTENT_Y, GOLD);
        slot(pose, SoulPylonContainer.SCROLL_X, SoulPylonContainer.CONTENT_Y, GOLD);
        pose.fill(leftPos + 96, topPos + 56, leftPos + 134, topPos + 58, EDGE);
        for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++)
            slot(pose, 34 + column * 18, 119 + row * 18, EDGE);
        for (int column = 0; column < 9; column++) slot(pose, 34 + column * 18, 177, EDGE);
    }
    private void slot(GuiGraphics pose, int x, int y, int border) {
        pose.fill(leftPos + x - 1, topPos + y - 1, leftPos + x + 17, topPos + y + 17, border);
        pose.fill(leftPos + x, topPos + y, leftPos + x + 16, topPos + y + 16, INNER);
    }
    @Override protected void renderLabels(GuiGraphics pose, int mouseX, int mouseY) {
        centered(pose, title, imageWidth / 2, 11, GOLD);
        centered(pose, text("cage"), SoulPylonContainer.CAGE_X + 8, 35, MUTED);
        centered(pose, text("scroll"), SoulPylonContainer.SCROLL_X + 8, 35, MUTED);
        Component energy = menu.cage().isEmpty() ? text("insert")
            : text("energy", SoulCage.displayAmount(SoulCage.energy(menu.cage())), SoulCage.displayAmount(SoulCage.capacity(menu.cage())));
        centered(pose, energy, imageWidth / 2, 89, CYAN);
        if (!menu.complete()) centered(pose, text("needs_items"), imageWidth / 2, 99, MUTED);
        pose.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, MUTED);
    }
    private void centered(GuiGraphics pose, Component text, int x, int y, int color) {
        pose.drawCenteredString(font, text, x, y, color);
    }
    private static Component text(String key, Object... args) {
        return Component.translatable("screen.soulcatcherplus.pylon_" + key, args);
    }
}

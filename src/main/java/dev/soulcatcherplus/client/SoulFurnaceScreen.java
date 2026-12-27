// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import dev.soulcatcherplus.item.SoulCage;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.soulcatcherplus.furnace.SoulFurnaceMenu;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.util.Mth;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;

public final class SoulFurnaceScreen extends AbstractContainerScreen<SoulFurnaceMenu> {
    public SoulFurnaceScreen(SoulFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 194;
        imageHeight = 185;
    }
    @Override public void render(PoseStack pose, int x, int y, float partialTick) {
        renderBackground(pose);
        super.render(pose, x, y, partialTick);
        renderTooltip(pose, x, y);
    }
    @Override protected void renderBg(PoseStack pose, float partialTick, int mouseX, int mouseY) {
        rect(pose, 0, 0, imageWidth, imageHeight, 0xFF39545D);
        rect(pose, 1, 1, imageWidth - 1, imageHeight - 1, 0xFF101D25);
        slot(pose, 47, 28);
        slot(pose, 47, 57);
        slot(pose, 131, 43);
        rect(pose, 75, 49, 118, 54, 0xFF243640);
        int fill = Mth.clamp(menu.progress(), 0, 1000) * 43 / 1000;
        rect(pose, 75, 49, 75 + fill, 54, 0xFF6DDDE9);
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) slot(pose, 17 + col * 18, 105 + row * 18);
        for (int col = 0; col < 9; col++) slot(pose, 17 + col * 18, 163);
    }
    @Override protected void renderLabels(PoseStack pose, int mouseX, int mouseY) {
        font.draw(pose, title, (imageWidth - font.width(title)) / 2f, 9, 0xFFB3E9E7);
        font.draw(pose, new TranslatableComponent("screen.soulcatcherplus.soul_furnace_energy",
                SoulCage.displayAmount(menu.energy()), SoulCage.displayAmount(menu.capacity())),
            17, 79, 0xFF6DDDE9);
        font.draw(pose, inventory.getDisplayName(), 17, 94, 0xFF9DB3B7);
    }
    private void slot(PoseStack pose, int x, int y) {
        rect(pose, x - 1, y - 1, x + 17, y + 17, 0xFF39545D);
        rect(pose, x, y, x + 16, y + 16, 0xFF09141C);
    }
    private void rect(PoseStack pose, int x0, int y0, int x1, int y1, int color) {
        fill(pose, leftPos + x0, topPos + y0, leftPos + x1, topPos + y1, color);
    }
}

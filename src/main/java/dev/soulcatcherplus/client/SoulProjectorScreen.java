// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import net.minecraft.client.gui.GuiGraphics;
import dev.soulcatcherplus.network.SoulNetwork;
import dev.soulcatcherplus.projector.ProjectorSettings;
import dev.soulcatcherplus.projector.SoulProjectorContainer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Button;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Local edits commit on release; a normal container mirror provides the authoritative settings. */
public final class SoulProjectorScreen extends AbstractContainerScreen<SoulProjectorContainer> {
    private ProjectorSettings local = ProjectorSettings.DEFAULT, requested;
    private final List<SettingSlider> sliders = new ArrayList<>();
    private EditBox hex;
    private Button rotate;
    private boolean updating, dirty;
    private int ticks, sentAt;

    public SoulProjectorScreen(SoulProjectorContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 300; imageHeight = 232;
        inventoryLabelX = 69; inventoryLabelY = SoulProjectorContainer.INVENTORY_Y - 12;
    }
    private static Component text(String key, Object... args) {
        return Component.translatable("screen.soulcatcherplus.projector_" + key, args);
    }
    @Override protected void init() {
        super.init();
        sliders.clear();
        local = menu.settings();
        for (Setting setting : Setting.values()) {
            SettingSlider slider = new SettingSlider(setting, leftPos + 90, topPos + 26 + sliders.size() * 20);
            sliders.add(addRenderableWidget(slider));
        }
        hex = addRenderableWidget(new EditBox(font, leftPos + 124, topPos + 109, 86, 16, text("color")));
        hex.setMaxLength(7);
        hex.setFilter(value -> value.matches("#?[0-9a-fA-F]{0,6}"));
        hex.setResponder(value -> {
            String digits = value.startsWith("#") ? value.substring(1) : value;
            if (!updating && digits.length() == 6) setColor(Integer.parseInt(digits, 16));
        });
        rotate = addRenderableWidget(Button.builder(text("rotate"), button -> {
            local = new ProjectorSettings(local.scale(), local.color(), local.angle(), local.opacity(), !local.rotating(), local.heightTenths());
            dirty = true; refresh(); commit();
        }).bounds(leftPos + 16, topPos + 79, 64, 18).build());
        addRenderableWidget(Button.builder(text("reset"), button -> {
            local = ProjectorSettings.DEFAULT; dirty = true; refresh(); commit();
        }).bounds(leftPos + 238, topPos + 108, 46, 18).build());
        int[] colors = {0x59D9FF, 0x66E68C, 0xB47CFF, 0xFFFFFF};
        for (int index = 0; index < colors.length; index++) {
            final int color = colors[index];
            addRenderableWidget(new Button(leftPos + 17 + index * 15, topPos + 111, 12, 12, Component.empty(),
                    button -> setColor(color), caption -> caption.get().copy()) {
                @Override protected void renderWidget(GuiGraphics pose, int mouseX, int mouseY, float partialTick) {
                    int x = getX(), y = getY();
                    pose.fill(x, y, x + width, y + height, isHovered() ? 0xFFFFFFFF : 0xFF53656A);
                    pose.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF000000 | color);
                }
            });
        }
        refresh();
    }
    private void setColor(int color) {
        local = new ProjectorSettings(local.scale(), color, local.angle(), local.opacity(), local.rotating(), local.heightTenths());
        dirty = true; refresh(); commit();
    }
    private void refresh() {
        updating = true;
        try {
            if (hex != null) hex.setValue(String.format(Locale.ROOT, "%06X", local.color()));
            if (rotate != null) rotate.setMessage(text(local.rotating() ? "stop" : "rotate"));
            sliders.forEach(SettingSlider::refreshValue);
        } finally { updating = false; }
    }
    private void commit() {
        if (!dirty || minecraft == null || minecraft.getConnection() == null) return;
        SoulNetwork.CHANNEL.sendToServer(new SoulNetwork.ProjectorUpdate(menu.containerId, local));
        requested = local; sentAt = ticks; dirty = false;
    }
    @Override protected void containerTick() {
        super.containerTick();
        ticks++; hex.tick();
        ProjectorSettings remote = menu.settings();
        if (requested != null) {
            if (remote.equals(requested) || ticks - sentAt > 100) requested = null;
            else return;
        }
        if (!dirty && !isDragging() && !hex.isFocused() && !remote.equals(local)) { local = remote; refresh(); }
    }
    @Override public void render(GuiGraphics pose, int mouseX, int mouseY, float partialTick) {
        renderBackground(pose); super.render(pose, mouseX, mouseY, partialTick); renderTooltip(pose, mouseX, mouseY);
    }
    @Override protected void renderBg(GuiGraphics pose, float partialTick, int mouseX, int mouseY) {
        pose.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF35515A);
        pose.fill(leftPos+1, topPos+1, leftPos+imageWidth-1, topPos+imageHeight-1, 0xFF101E27);
        pose.fill(leftPos+16, topPos+24, leftPos+284, topPos+25, 0xFF35515A);
        for (var slot : menu.slots) slot(pose, slot.x, slot.y);
        pose.fill(leftPos+215, topPos+108, leftPos+233, topPos+126, 0xFF53656A);
        pose.fill(leftPos+216, topPos+109, leftPos+232, topPos+125, 0xFF000000 | local.color());
    }
    private void slot(GuiGraphics pose, int x, int y) {
        pose.fill(leftPos+x-1, topPos+y-1, leftPos+x+17, topPos+y+17, 0xFF53656A);
        pose.fill(leftPos+x, topPos+y, leftPos+x+16, topPos+y+16, 0xFF08141C);
    }
    @Override protected void renderLabels(GuiGraphics pose, int mouseX, int mouseY) {
        pose.drawCenteredString(font, title, imageWidth / 2, 10, 0xA9DED9);
        Component scroll = text("scroll");
        pose.drawCenteredString(font, scroll, 48, 33, 0x8DA6A6);
        pose.drawString(font, text("color"), 90, 113, 0x8DA6A6);
        pose.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x8DA6A6);
    }
    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (isDragging() && getFocused() instanceof SettingSlider slider)
            return slider.mouseDragged(x, y, button, dx, dy);
        return super.mouseDragged(x, y, button, dx, dy);
    }
    @Override public boolean keyReleased(int key, int scan, int modifiers) {
        boolean result = super.keyReleased(key, scan, modifiers); commit(); return result;
    }
    @Override public boolean mouseReleased(double x, double y, int button) {
        boolean result = super.mouseReleased(x, y, button); commit(); return result;
    }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (hex.isFocused() && key != GLFW.GLFW_KEY_ESCAPE) {
            if (hex.keyPressed(key, scan, modifiers) || minecraft.options.keyInventory.matches(key, scan)) return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE || minecraft.options.keyInventory.matches(key, scan)) commit();
        return super.keyPressed(key, scan, modifiers);
    }
    @Override public boolean charTyped(char character, int modifiers) { return hex.charTyped(character, modifiers) || super.charTyped(character, modifiers); }
    @Override public void onClose() { commit(); super.onClose(); }
    @Override public void removed() { commit(); super.removed(); }

    private enum Setting {
        SCALE("scale", 25, 400), ANGLE("angle", 0, 359), OPACITY("opacity", 10, 100),
        HEIGHT("height", 0, ProjectorSettings.MAX_HEIGHT_TENTHS);

        final String key;
        final int min, max;
        Setting(String key, int min, int max) {
            this.key = key;
            this.min = min;
            this.max = max;
        }
        int read(ProjectorSettings settings) {
            return switch (this) {
                case SCALE -> settings.scale();
                case ANGLE -> settings.angle();
                case OPACITY -> settings.opacity();
                case HEIGHT -> settings.heightTenths();
            };
        }
    }

    private final class SettingSlider extends AbstractSliderButton {
        private final Setting kind;
        SettingSlider(Setting kind, int x, int y) { super(x, y, 194, 20, Component.empty(), 0); this.kind = kind; refreshValue(); }
        void refreshValue() {
            value = (kind.read(local) - kind.min) / (double)(kind.max - kind.min);
            updateMessage();
        }
        @Override protected void updateMessage() {
            setMessage(text(kind.key, kind == Setting.HEIGHT ? Double.toString(local.heightBlocks()) : kind.read(local)));
        }
        @Override protected void applyValue() {
            int next = kind.min + (int)Math.round(value * (kind.max - kind.min));
            local = new ProjectorSettings(kind == Setting.SCALE ? next : local.scale(), local.color(),
                kind == Setting.ANGLE ? next : local.angle(), kind == Setting.OPACITY ? next : local.opacity(),
                local.rotating(), kind == Setting.HEIGHT ? next : local.heightTenths());
            dirty = true; updateMessage();
        }
    }
}

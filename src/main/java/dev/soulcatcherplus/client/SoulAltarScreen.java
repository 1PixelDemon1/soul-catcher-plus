// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import dev.soulcatcherplus.item.SoulCage;

import com.mojang.blaze3d.matrix.MatrixStack;
import dev.soulcatcherplus.altar.SoulAltarMenu;
import dev.soulcatcherplus.data.SoulBalance;
import dev.soulcatcherplus.network.SoulNetwork;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import org.lwjgl.glfw.GLFW;

public final class SoulAltarScreen extends ContainerScreen<SoulAltarMenu> {
    private static final int LIST_X = 15, LIST_Y = 52, LIST_WIDTH = 138, ROW_HEIGHT = 13, VISIBLE_ROWS = 6;
    private static final int LIST_HEIGHT = VISIBLE_ROWS * ROW_HEIGHT, TRACK_X = LIST_X + LIST_WIDTH;
    private static final int TRACK_WIDTH = 6, THUMB_HEIGHT = 14, TRAVEL = LIST_HEIGHT - THUMB_HEIGHT;
    private static final int FRAME = 0xFF3A555B, BACK = 0xFF111E26, MUTE = 0xFF9DB3B7, TEXT = 0xFFDEEDEB, CYAN = 0xFF75DFE4;
    private List<SoulNetwork.Row> rows = new ArrayList<>();
    private final List<SoulNetwork.Row> filtered = new ArrayList<>();
    private final HashMap<java.util.UUID, Integer> forms = new HashMap<>();
    private SoulNetwork.Row selected;
    private TextFieldWidget search;
    private Button inscribe;
    private String query = "";
    private int offset;
    private boolean scrolling;
    private double grabOffset;
    private boolean loaded;

    public SoulAltarScreen(SoulAltarMenu menu, PlayerInventory player, ITextComponent title) {
        super(menu, player, title);
        imageWidth = 312;
        imageHeight = 232;
    }

    private static ITextComponent text(String key, Object... args) {
        return new TranslationTextComponent("screen.soulcatcherplus.altar_" + key, args);
    }

    @Override protected void init() {
        super.init();
        scrolling = false;
        search = addButton(new TextFieldWidget(font, leftPos + LIST_X, topPos + 30, LIST_WIDTH, 16, text("search")));
        search.setMaxLength(64);
        search.setSuggestion(query.isEmpty() ? text("search").getString() : "");
        search.setValue(query);
        search.setResponder(value -> {
            query = value;
            search.setSuggestion(query.isEmpty() ? text("search").getString() : "");
            offset = 0;
            filter();
        });
        inscribe = addButton(new Button(leftPos + 170, topPos + 110, 126, 18, text("write"), button -> {
            if (ready()) SoulNetwork.CHANNEL.sendToServer(new SoulNetwork.AltarInscribe(menu.containerId, selected.id()));
        }));
        inscribe.active = ready();
    }

    public void update(SoulNetwork.State state) {
        rows = state.rows();
        loaded = true;
        var perType = new HashMap<String, Integer>();
        forms.clear();
        for (var row : rows) forms.put(row.id(), perType.merge(row.entityType(), 1, Integer::sum));
        var wanted = selected == null ? state.selected() : selected.id();
        selected = rows.stream().filter(row -> row.id().equals(wanted)).findFirst().orElse(null);
        filter();
    }

    private void filter() {
        String needle = query.trim().toLowerCase(Locale.ROOT);
        filtered.clear();
        for (var row : rows) {
            if (label(row).toLowerCase(Locale.ROOT).contains(needle) || row.entityType().contains(needle)) filtered.add(row);
        }
        offset = MathHelper.clamp(offset, 0, maxOffset());
        if (maxOffset() == 0) scrolling = false;
    }

    private int maxOffset() { return Math.max(0, filtered.size() - VISIBLE_ROWS); }

    private String label(SoulNetwork.Row row) {
        String name = row.name().isEmpty() ? row.entityType() : row.displayName();
        int form = forms.getOrDefault(row.id(), 1);
        return form == 1 ? name : name + " #" + form;
    }

    private boolean ready() {
        return selected != null && menu.hasPaper() && !menu.resultOccupied() && menu.energy() >= selected.cost() && menu.capacity() > 0;
    }

    private ITextComponent status() {
        if (!loaded) return text("loading");
        if (menu.resultOccupied()) return text("take");
        if (selected == null) return text("choose");
        if (menu.capacity() == 0 || !menu.hasPaper()) return text("inputs");
        if (menu.energy() < selected.cost()) return text("insufficient");
        return text("ready");
    }

    @Override public void tick() {
        super.tick();
        search.tick();
        inscribe.active = ready();
    }

    @Override public void render(MatrixStack pose, int mouseX, int mouseY, float partialTick) {
        renderBackground(pose);
        super.render(pose, mouseX, mouseY, partialTick);
        renderTooltip(pose, mouseX, mouseY);
        int index = rowAt(mouseX, mouseY);
        if (index >= 0 && inventory.getCarried().isEmpty()) {
            var row = filtered.get(index);
            renderTooltip(pose, new net.minecraft.util.text.StringTextComponent(label(row)), mouseX, mouseY);
        }
    }

    @Override protected void renderBg(MatrixStack pose, float partialTick, int mouseX, int mouseY) {
        paint(pose, 0, 0, imageWidth, imageHeight, FRAME);
        paint(pose, 1, 1, imageWidth - 1, imageHeight - 1, BACK);
        paint(pose, 15, 24, 297, 25, FRAME);
        paint(pose, 161, 30, 162, 130, FRAME);
        paint(pose, 15, 134, 297, 135, FRAME);
        paint(pose, LIST_X, LIST_Y, LIST_X + LIST_WIDTH, LIST_Y + LIST_HEIGHT, 0xFF0B161D);
        for (int line = 0; line < VISIBLE_ROWS && offset + line < filtered.size(); line++) {
            var row = filtered.get(offset + line);
            int y = LIST_Y + line * ROW_HEIGHT;
            boolean active = selected != null && selected.id().equals(row.id());
            if (active || rowAt(mouseX, mouseY) == offset + line) {
                paint(pose, LIST_X, y, LIST_X + LIST_WIDTH, y + ROW_HEIGHT, active ? 0xFF24454D : 0xFF192F37);
                if (active) paint(pose, LIST_X, y, LIST_X + 2, y + ROW_HEIGHT, CYAN);
            }
        }
        if (maxOffset() > 0) {
            int y = LIST_Y + (int)Math.round(thumbPosition());
            paint(pose, TRACK_X + 1, LIST_Y, TRACK_X + TRACK_WIDTH, LIST_Y + LIST_HEIGHT, 0xFF22333C);
            paint(pose, TRACK_X + 1, y, TRACK_X + TRACK_WIDTH, y + THUMB_HEIGHT, CYAN);
        }
        slot(pose, SoulAltarMenu.CAGE_X, SoulAltarMenu.INPUT_Y);
        slot(pose, SoulAltarMenu.PAPER_X, SoulAltarMenu.INPUT_Y);
        slot(pose, SoulAltarMenu.RESULT_X, SoulAltarMenu.INPUT_Y);
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) slot(pose, 75 + col * 18, 151 + row * 18);
        for (int col = 0; col < 9; col++) slot(pose, 75 + col * 18, 209);
    }

    @Override protected void renderLabels(MatrixStack pose, int mouseX, int mouseY) {
        font.draw(pose, title, 15, 9, CYAN);
        for (int line = 0; line < VISIBLE_ROWS && offset + line < filtered.size(); line++) {
            var row = filtered.get(offset + line);
            font.draw(pose, font.plainSubstrByWidth(label(row), LIST_WIDTH - 10), LIST_X + 4, LIST_Y + line * ROW_HEIGHT + 3,
                SoulBalance.isBossSoul(row.maxHealth()) ? 0xFFCBA2FF : TEXT);
        }
        if (filtered.isEmpty())
            font.draw(pose, text(loaded ? (rows.isEmpty() ? "empty" : "no_matches") : "loading"), LIST_X + 4, LIST_Y + 7, MUTE);
        font.draw(pose, font.plainSubstrByWidth(selected == null ? text("choose").getString() : label(selected), 125), 170, 31, TEXT);
        center(pose, text("cage"), SoulAltarMenu.CAGE_X + 8, 49);
        center(pose, text("paper"), SoulAltarMenu.PAPER_X + 8, 49);
        center(pose, text("scroll"), SoulAltarMenu.RESULT_X + 8, 49);
        font.draw(pose, ">", 250, 65, CYAN);
        font.draw(pose, text("cost", selected == null ? "—" : selected.cost()), 170, 82, TEXT);
        font.draw(pose, text("energy", SoulCage.displayAmount(menu.energy()), SoulCage.displayAmount(menu.capacity())), 170, 96, CYAN);
        font.draw(pose, font.plainSubstrByWidth(status().getString(), 123), 169, 138, MUTE);
        font.draw(pose, inventory.getDisplayName(), 75, 140, MUTE);
    }

    private void center(MatrixStack pose, ITextComponent value, int x, int y) {
        font.draw(pose, value, x - font.width(value) / 2f, y, MUTE);
    }
    private void slot(MatrixStack pose, int x, int y) {
        paint(pose, x - 1, y - 1, x + 17, y + 17, FRAME);
        paint(pose, x, y, x + 16, y + 16, 0xFF08141B);
    }
    private void paint(MatrixStack pose, int x0, int y0, int x1, int y1, int color) {
        fill(pose, leftPos + x0, topPos + y0, leftPos + x1, topPos + y1, color);
    }
    private boolean overList(double x, double y) {
        return x >= leftPos + LIST_X && x < leftPos + TRACK_X + TRACK_WIDTH
            && y >= topPos + LIST_Y && y < topPos + LIST_Y + LIST_HEIGHT;
    }
    private int rowAt(double x, double y) {
        if (!overList(x, y) || x >= leftPos + LIST_X + LIST_WIDTH) return -1;
        int index = offset + (int)(y - topPos - LIST_Y) / ROW_HEIGHT;
        return index < filtered.size() ? index : -1;
    }
    private double thumbPosition() {
        return offset * (double)TRAVEL / maxOffset();
    }
    private void dragScroll(double y) {
        double position = MathHelper.clamp(y - topPos - LIST_Y - grabOffset, 0, TRAVEL);
        offset = (int)Math.round(position * maxOffset() / TRAVEL);
    }
    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 && maxOffset() > 0 && overList(x, y) && x >= leftPos + TRACK_X) {
            search.setFocus(false);
            setFocused(null);
            scrolling = true;
            double localY = y - topPos - LIST_Y;
            double thumb = thumbPosition();
            if (localY >= Math.round(thumb) && localY < Math.round(thumb) + THUMB_HEIGHT) {
                grabOffset = localY - thumb;
            } else {
                grabOffset = THUMB_HEIGHT / 2.0;
                dragScroll(y);
            }
            return true;
        }
        if (button == 0 && rowAt(x, y) >= 0) {
            search.setFocus(false);
            selected = filtered.get(rowAt(x, y));
            inscribe.active = ready();
            return true;
        }
        if (!search.isMouseOver(x, y)) search.setFocus(false);
        return super.mouseClicked(x, y, button);
    }
    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (scrolling && button == 0) {
            dragScroll(y);
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }
    @Override public boolean mouseReleased(double x, double y, int button) {
        if (scrolling && button == 0) {
            scrolling = false;
            return true;
        }
        return super.mouseReleased(x, y, button);
    }
    boolean scrollList(double x, double y, double delta) {
        if (delta == 0 || !overList(x, y) || maxOffset() == 0) return false;
        offset = MathHelper.clamp(offset + (delta > 0 ? -1 : 1), 0, maxOffset());
        return true;
    }
    @Override public boolean mouseScrolled(double x, double y, double delta) {
        return scrollList(x, y, delta) || super.mouseScrolled(x, y, delta);
    }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (search.isFocused() && key != GLFW.GLFW_KEY_ESCAPE) {
            if (search.keyPressed(key, scan, modifiers) || minecraft.options.keyInventory.matches(key, scan)) return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
    @Override public boolean charTyped(char c, int modifiers) {
        return search.charTyped(c, modifiers) || super.charTyped(c, modifiers);
    }
}

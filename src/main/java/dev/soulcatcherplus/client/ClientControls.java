// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import dev.soulcatcherplus.entity.SoulWyrmEntity;

import com.mojang.blaze3d.platform.InputConstants;
import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.item.SoulScythe;
import dev.soulcatcherplus.network.SoulNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** In-game shortcuts; Screens own release events after Minecraft clears KeyMapping state. */
public final class ClientControls {
    private static final String CATEGORY = "key.categories.soulcatcherplus";
    public static final KeyMapping COLLECTION = new KeyMapping("key.soulcatcherplus.collection",
        InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, CATEGORY);
    public static final KeyMapping COMMAND_WHEEL = new KeyMapping("key.soulcatcherplus.command_wheel",
        InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    private static boolean wheelBlockedUntilRelease;
    private static InputConstants.Key heldScanBinding;
    private static boolean scanWheelDown;

    static boolean canUseMenus(Minecraft client) {
        return client.level != null && client.player != null && client.player.isAlive()
            && !client.player.isSpectator() && dev.soulcatcherplus.item.SoulMedium.baseSlots(client.player) > 0
            && client.getConnection() != null && client.isWindowActive();
    }
    public static void tick() {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && client.player.getVehicle() instanceof SoulWyrmEntity) {
            client.options.keySprint.setDown(false);
            client.player.setSprinting(false);
        }
        boolean collection = false, wheel = false;
        while (COLLECTION.consumeClick()) collection = true;
        while (COMMAND_WHEEL.consumeClick()) wheel = true;
        if (!canUseMenus(client)) {
            scanWheelDown = false;
            wheelBlockedUntilRelease = false;
            return;
        }
        if (wheelBlockedUntilRelease && !wheelHeld()) wheelBlockedUntilRelease = false;
        if (client.screen != null) return;
        if (collection) SoulNetwork.Client.send(new SoulNetwork.Request(SoulNetwork.Action.OPEN, null));
        else if (wheel && !wheelBlockedUntilRelease && wheelHeld()) client.setScreen(new SoulWheelScreen());
    }
    public static void key(int key, int scan, int action) {
        if (action == GLFW.GLFW_PRESS
                && (key == GLFW.GLFW_KEY_LEFT_CONTROL || key == GLFW.GLFW_KEY_RIGHT_CONTROL)) {
            Minecraft client = Minecraft.getInstance();
            if (client.screen == null && client.isWindowActive() && client.getConnection() != null
                    && client.player != null && client.player.getVehicle() instanceof SoulWyrmEntity wyrm)
                SoulNetwork.Client.send(new SoulNetwork.WyrmPhaseToggle(wyrm.getId()));
        }
        if (!COMMAND_WHEEL.matches(key, scan)) return;
        if (action == GLFW.GLFW_RELEASE) wheelTriggerReleased();
        else if (action == GLFW.GLFW_PRESS) {
            heldScanBinding = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(COMMAND_WHEEL);
            scanWheelDown = true;
        }
    }
    static void wheelTriggerReleased() {
        scanWheelDown = false;
        wheelBlockedUntilRelease = false;
    }
    static void wheelClosed() { wheelBlockedUntilRelease = true; }
    static boolean wheelHeld() {
        if (COMMAND_WHEEL.isUnbound()) return false;
        InputConstants.Key key = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(COMMAND_WHEEL);
        long window = Minecraft.getInstance().getWindow().getWindow();
        if (key.getType() == InputConstants.Type.MOUSE)
            return GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
        if (key.getType() == InputConstants.Type.KEYSYM)
            return InputConstants.isKeyDown(window, key.getValue());
        // Scancodes have no direct GLFW polling API; matching press/release events own this state.
        return key.equals(heldScanBinding) && scanWheelDown;
    }
    private ClientControls() {}
}

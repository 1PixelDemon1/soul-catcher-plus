// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import dev.soulcatcherplus.entity.SoulWyrmEntity;

import com.mojang.blaze3d.platform.InputConstants;
import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.network.SoulNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;


/** In-game shortcuts; Screens own release events after Minecraft clears KeyMapping state. */
public final class ClientControls {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(net.minecraft.resources.Identifier.fromNamespaceAndPath(SoulCatcherPlus.ID,"controls"));
    public static final KeyMapping COLLECTION = new KeyMapping("key.soulcatcherplus.collection",
        InputConstants.Type.KEYBOARD, InputConstants.KEY_O, CATEGORY, 0);
    public static final KeyMapping COMMAND_WHEEL = new KeyMapping("key.soulcatcherplus.command_wheel",
        InputConstants.Type.KEYBOARD, InputConstants.KEY_R, CATEGORY, 1);
    private static boolean wheelBlockedUntilRelease;
    private static InputConstants.Key heldScanBinding;
    private static boolean scanWheelDown;

    // Let the altar list consume the wheel before generic inventory handlers.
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
        if (client.gui.screen() != null) return;
        if (collection) net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new SoulNetwork.Request(SoulNetwork.Action.OPEN, null));
        else if (wheel && !wheelBlockedUntilRelease && wheelHeld()) client.gui.setScreen(new SoulWheelScreen());
    }
    public static void key(int action, net.minecraft.client.input.KeyEvent info) {
        var client = Minecraft.getInstance();
        int key = info.key();
        if (action == InputConstants.PRESS
                && (key == InputConstants.KEY_LCONTROL || key == InputConstants.KEY_RCONTROL)
                && client.gui.screen() == null && client.isWindowActive() && client.getConnection() != null
                && client.player != null && client.player.getVehicle() instanceof SoulWyrmEntity mount) {
            net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new SoulNetwork.WyrmPhaseToggle(mount.getId()));
        }
        if (!COMMAND_WHEEL.matches(info)) return;
        if (action == InputConstants.RELEASE) wheelTriggerReleased();
        else if (action == InputConstants.PRESS) {
            heldScanBinding = net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(COMMAND_WHEEL);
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
        InputConstants.Key key = net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(COMMAND_WHEEL);
        if(key.getType()==InputConstants.Type.KEYBOARD) return InputConstants.isKeyDown(key.getValue());
        return key.equals(heldScanBinding) && scanWheelDown;
    }
    public static void mouse(int action, net.minecraft.client.input.MouseButtonInfo info) {
        var key=InputConstants.Type.MOUSE.getOrCreate(info.button());
        if(!COMMAND_WHEEL.matches(key)) return;
        if(action==InputConstants.RELEASE) wheelTriggerReleased();
        else if(action==InputConstants.PRESS) { heldScanBinding=key;scanWheelDown=true; }
    }

    private ClientControls() {}
}

// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.client;

import net.minecraft.client.util.InputMappings;
import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.entity.SoulWyrmEntity;
import dev.soulcatcherplus.item.SoulMedium;
import dev.soulcatcherplus.network.SoulNetwork;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** In-game shortcuts; Screens own release events after Minecraft clears KeyBinding state. */
@Mod.EventBusSubscriber(modid = SoulCatcherPlus.ID, value = Dist.CLIENT)
public final class ClientControls {
    private static final String CATEGORY = "key.categories.soulcatcherplus";
    public static final KeyBinding COLLECTION = new KeyBinding("key.soulcatcherplus.collection",
        KeyConflictContext.IN_GAME, InputMappings.Type.KEYSYM, GLFW.GLFW_KEY_O, CATEGORY);
    public static final KeyBinding COMMAND_WHEEL = new KeyBinding("key.soulcatcherplus.command_wheel",
        KeyConflictContext.IN_GAME, InputMappings.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    private static boolean wheelBlockedUntilRelease;
    private static InputMappings.Input heldScanBinding;
    private static boolean scanWheelDown;
    private static SoulWyrmEntity phaseMount;
    private static boolean phaseHeld;

    static boolean canUseMenus(Minecraft client) {
        return client.level != null && client.player != null && client.player.isAlive()
            && !client.player.isSpectator() && SoulMedium.baseSlots(client.player) > 0
            && client.getConnection() != null && client.isWindowActive();
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && client.player.getVehicle() instanceof SoulWyrmEntity) {
            client.options.keySprint.setDown(false);
            client.player.setSprinting(false);
        }
        if (event.phase != TickEvent.Phase.END) return;
        updatePhaseInput(client);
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
        if (collection) SoulNetwork.CHANNEL.sendToServer(new SoulNetwork.Request(SoulNetwork.Action.OPEN, null));
        else if (wheel && !wheelBlockedUntilRelease && wheelHeld()) client.setScreen(new SoulWheelScreen());
    }
    private static void updatePhaseInput(Minecraft client) {
        SoulWyrmEntity mount = client.player != null && client.player.getVehicle() instanceof SoulWyrmEntity wyrm ? wyrm : null;
        if (client.getConnection() == null) {
            phaseMount = null;
            phaseHeld = false;
            return;
        }
        if (phaseMount != mount) {
            if (phaseHeld && phaseMount != null) {
                SoulNetwork.CHANNEL.sendToServer(new SoulNetwork.WyrmPhaseInput(phaseMount.getId(), false));
            }
            phaseMount = mount;
            phaseHeld = false;
        }
        if (mount == null) return;
        long window = client.getWindow().getWindow();
        boolean held = client.screen == null && client.isWindowActive()
            && (InputMappings.isKeyDown(window, GLFW.GLFW_KEY_LEFT_CONTROL)
                || InputMappings.isKeyDown(window, GLFW.GLFW_KEY_RIGHT_CONTROL));
        if (phaseHeld != held) {
            phaseHeld = held;
            SoulNetwork.CHANNEL.sendToServer(new SoulNetwork.WyrmPhaseInput(mount.getId(), held));
        }
    }

    @SubscribeEvent public static void key(InputEvent.KeyInputEvent event) {
        if (!COMMAND_WHEEL.matches(event.getKey(), event.getScanCode())) return;
        if (event.getAction() == GLFW.GLFW_RELEASE) wheelTriggerReleased();
        else if (event.getAction() == GLFW.GLFW_PRESS) {
            heldScanBinding = COMMAND_WHEEL.getKey();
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
        InputMappings.Input key = COMMAND_WHEEL.getKey();
        long window = Minecraft.getInstance().getWindow().getWindow();
        if (key.getType() == InputMappings.Type.MOUSE)
            return GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
        if (key.getType() == InputMappings.Type.KEYSYM)
            return InputMappings.isKeyDown(window, key.getValue());
        // Scancodes have no direct GLFW polling API; matching press/release events own this state.
        return key.equals(heldScanBinding) && scanWheelDown;
    }
    private ClientControls() {}
}

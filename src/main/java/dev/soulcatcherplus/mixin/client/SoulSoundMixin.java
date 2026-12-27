// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(net.minecraft.client.sounds.SoundEngine.class)
abstract class SoulSoundMixin {
    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void suppress(net.minecraft.client.resources.sounds.SoundInstance sound, CallbackInfo ci) {
        if (dev.soulcatcherplus.client.SoulMusic.suppress(sound)) ci.cancel();
    }
}

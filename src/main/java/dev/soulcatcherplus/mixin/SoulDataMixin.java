// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.SoulData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class SoulDataMixin implements SoulData {
    @Unique private boolean soulcatcherplus$loaded;

    @Override public void soulcatcherplus$markFresh() { soulcatcherplus$loaded = false; }
    @Override public boolean soulcatcherplus$loaded() { return soulcatcherplus$loaded; }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void constructed(CallbackInfo ci) {
        dev.soulcatcherplus.companion.SoulSpawnContext.constructed((Entity)(Object)this);
    }

    @Unique private CompoundTag soulcatcherplus$data;

    @Override
    public CompoundTag soulcatcherplus$data() {
        if (soulcatcherplus$data == null) soulcatcherplus$data = new CompoundTag();
        return soulcatcherplus$data;
    }

    @Inject(method = "saveWithoutId", at = @At("HEAD"))
    private void saveSoulData(net.minecraft.world.level.storage.ValueOutput output, CallbackInfo ci) {
        if (soulcatcherplus$data != null && !soulcatcherplus$data.isEmpty())
            output.store("soulcatcherplus:data", CompoundTag.CODEC, soulcatcherplus$data);
    }

    @Inject(method = "load", at = @At("HEAD"))
    private void loadSoulData(net.minecraft.world.level.storage.ValueInput input, CallbackInfo ci) {
        soulcatcherplus$loaded = true;
        soulcatcherplus$data = input.read("soulcatcherplus:data", CompoundTag.CODEC).orElse(null);
    }

    @Inject(method = "teleport", at = @At("HEAD"), cancellable = true)
    private void preventPylonTravel(net.minecraft.world.level.portal.TeleportTransition transition,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Entity> ci) {
        Entity entity = (Entity)(Object)this;
        if (entity.level() != transition.newLevel() && dev.soulcatcherplus.pylon.PylonSouls.isPylon(entity)) ci.setReturnValue(null);
    }
}

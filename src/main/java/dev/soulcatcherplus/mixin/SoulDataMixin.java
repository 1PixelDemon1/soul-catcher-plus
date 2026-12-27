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
    private void saveSoulData(CompoundTag tag, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<CompoundTag> ci) {
        if (soulcatcherplus$data != null && !soulcatcherplus$data.isEmpty()) {
            tag.put("soulcatcherplus:data", soulcatcherplus$data.copy());
        }
    }

    @Inject(method = "load", at = @At("HEAD"))
    private void loadSoulData(CompoundTag tag, CallbackInfo ci) {
        soulcatcherplus$loaded = true;
        soulcatcherplus$data = tag.contains("soulcatcherplus:data", 10)
            ? tag.getCompound("soulcatcherplus:data").copy() : null;
    }

    @Inject(method = "changeDimension", at = @At("HEAD"), cancellable = true)
    private void preventPylonTravel(net.minecraft.server.level.ServerLevel level,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Entity> ci) {
        if (dev.soulcatcherplus.pylon.PylonSouls.isPylon((Entity)(Object)this)) ci.setReturnValue(null);
    }
}

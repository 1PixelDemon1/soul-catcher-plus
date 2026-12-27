// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.item;

import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.entity.SoulRemnant;
import java.util.List;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;

public final class InactiveSoulScroll extends Item {
    private static final TextColor FADED_BLUE = TextColor.fromRgb(0xB4D7E8);
    // Forge calls the item hook immediately before the vanilla void check in 26.3.
    private static final double VOID_DEPTH = 64;

    public InactiveSoulScroll() {
        super(new Properties().setId(dev.soulcatcherplus.SoulRegistry.key(net.minecraft.core.registries.Registries.ITEM, "inactive_soul_scroll")).stacksTo(1));
    }

    @Override public Component getName(ItemStack stack) {
        return super.getName(stack).copy().withStyle(style -> style.withColor(FADED_BLUE));
    }

    @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }

    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity item) {
        if (!(item.level() instanceof ServerLevel world) || item.getY() >= world.getMinY() - VOID_DEPTH
                || !world.dimension().equals(Level.END)
                || !(item.getOwner() instanceof ServerPlayer player)
                || !player.isAlive() || player.isSpectator()) return false;

        ForgottenSoulScroll scroll = SoulCatcherPlus.FORGOTTEN_SOUL_SCROLL.get();
        var soul = scroll.readSoul(scroll.preset(SoulCatcherPlus.SOUL_WYRM.get()), world);
        SoulRemnant remnant = SoulCatcherPlus.REMNANT.get().create(world, net.minecraft.world.entity.EntitySpawnReason.LOAD);
        if (soul == null || remnant == null) return false;
        remnant.initialize(player, soul);
        placeInFront(remnant, player);
        if (!world.addFreshEntity(remnant)) return false;
        item.discard();
        world.sendParticles(ParticleTypes.SOUL, remnant.getX(), remnant.getY() + 0.4, remnant.getZ(),
            12, 0.25, 0.3, 0.25, 0.025);
        world.playSound(null, remnant.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.NEUTRAL, 0.8f, 0.7f);
        return true;
    }

    private static void placeInFront(SoulRemnant remnant, ServerPlayer player) {
        // A player watching the scroll fall may be looking straight down.
        Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
        double height = player.getEyeY() - remnant.getBbHeight() * 0.75;
        remnant.snapTo(player.getX(), height, player.getZ());
        for (double distance = 0.5; distance <= 2; distance += 0.5) {
            Vec3 next = player.position().add(forward.scale(distance));
            if (!player.level().noCollision(remnant, remnant.getBoundingBox().move(forward.scale(0.5)))) break;
            remnant.snapTo(next.x, height, next.z);
        }
    }
}

// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.item;

import dev.soulcatcherplus.SoulCatcherPlus;
import dev.soulcatcherplus.entity.SoulRemnant;
import java.util.List;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.Color;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

public final class InactiveSoulScroll extends Item {
    private static final Color FADED_BLUE = Color.fromRgb(0xB4D7E8);
    // Forge calls the item hook immediately before the vanilla void check in 1.16.5.
    private static final double VOID_Y = -64;

    public InactiveSoulScroll() {
        super(new Properties().tab(SoulCatcherPlus.SOUL_TAB).stacksTo(1));
    }

    @Override public ITextComponent getName(ItemStack stack) {
        return super.getName(stack).copy().withStyle(style -> style.withColor(FADED_BLUE));
    }

    @Override public void appendHoverText(ItemStack stack, World world, List<ITextComponent> tooltip, ITooltipFlag flag) {
        tooltip.add(new TranslationTextComponent(getDescriptionId() + ".hint").withStyle(TextFormatting.GRAY));
    }

    @Override public boolean onEntityItemUpdate(ItemStack stack, ItemEntity item) {
        if (item.getY() >= VOID_Y || !(item.level instanceof ServerWorld world)
                || !world.dimension().equals(World.END) || item.getThrower() == null
                || !(world.getPlayerByUUID(item.getThrower()) instanceof ServerPlayerEntity player)
                || !player.isAlive() || player.isSpectator()) return false;

        ForgottenSoulScroll scroll = SoulCatcherPlus.FORGOTTEN_SOUL_SCROLL.get();
        var soul = scroll.readSoul(scroll.preset(SoulCatcherPlus.SOUL_WYRM.get()), world);
        SoulRemnant remnant = SoulCatcherPlus.REMNANT.get().create(world);
        if (soul == null || remnant == null) return false;
        remnant.initialize(player, soul);
        placeInFront(remnant, player);
        if (!world.addFreshEntity(remnant)) return false;
        item.remove();
        world.sendParticles(ParticleTypes.SOUL, remnant.getX(), remnant.getY() + 0.4, remnant.getZ(),
            12, 0.25, 0.3, 0.25, 0.025);
        world.playSound(null, remnant.blockPosition(), SoundEvents.SOUL_ESCAPE, SoundCategory.NEUTRAL, 0.8f, 0.7f);
        return true;
    }

    private static void placeInFront(SoulRemnant remnant, ServerPlayerEntity player) {
        // A player watching the scroll fall may be looking straight down.
        Vector3d forward = Vector3d.directionFromRotation(0, player.yRot);
        double height = player.getEyeY() - remnant.getBbHeight() * 0.75;
        remnant.moveTo(player.getX(), height, player.getZ());
        for (double distance = 0.5; distance <= 2; distance += 0.5) {
            Vector3d next = player.position().add(forward.scale(distance));
            if (!player.level.noCollision(remnant, remnant.getBoundingBox().move(forward.scale(0.5)))) break;
            remnant.moveTo(next.x, height, next.z);
        }
    }
}

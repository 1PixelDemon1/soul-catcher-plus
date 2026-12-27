// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.item;

import dev.soulcatcherplus.data.SummonRules;
import net.minecraft.world.item.Tiers;

/** Player base attack speed is 4; iron attacks at 0.7/s, higher tiers at 0.8/s. */
public enum ScytheTier {
    IRON(Tiers.IRON, 5, -3.3f, 1),
    DIAMOND(Tiers.DIAMOND, 4, -3.2f, 2),
    NETHERITE(Tiers.NETHERITE, 4, -3.2f, 3),
    SUPREME(Tiers.NETHERITE, 5, -3.2f, 4),
    // The modifier adds to netherite's 4 damage and the player's base 1 damage.
    DEBUG(Tiers.NETHERITE, 295, -3.2f, SummonRules.UNLIMITED_SLOTS);

    final Tiers material;
    final int damageModifier;
    final float speedModifier;
    final int summonLimit;
    ScytheTier(Tiers material, int damageModifier, float speedModifier, int summonLimit) {
        this.material = material; this.damageModifier = damageModifier;
        this.speedModifier = speedModifier; this.summonLimit = summonLimit;
    }
}

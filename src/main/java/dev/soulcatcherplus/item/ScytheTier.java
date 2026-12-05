// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.item;

import dev.soulcatcherplus.data.SummonRules;
import net.minecraft.item.ItemTier;

/** Player base attack speed is 4; iron attacks at 0.7/s, higher tiers at 0.8/s. */
public enum ScytheTier {
    IRON(ItemTier.IRON, 5, -3.3f, 1),
    DIAMOND(ItemTier.DIAMOND, 4, -3.2f, 2),
    NETHERITE(ItemTier.NETHERITE, 4, -3.2f, 3),
    SUPREME(ItemTier.NETHERITE, 5, -3.2f, 4),
    // The modifier adds to netherite's 4 damage and the player's base 1 damage.
    DEBUG(ItemTier.NETHERITE, 295, -3.2f, SummonRules.UNLIMITED_SLOTS);

    final ItemTier material;
    final int damageModifier;
    final float speedModifier;
    final int summonLimit;
    ScytheTier(ItemTier material, int damageModifier, float speedModifier, int summonLimit) {
        this.material = material; this.damageModifier = damageModifier;
        this.speedModifier = speedModifier; this.summonLimit = summonLimit;
    }
}

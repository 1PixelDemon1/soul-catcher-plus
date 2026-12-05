// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.item;

import dev.soulcatcherplus.data.SummonRules;
import net.minecraft.world.item.ToolMaterial;

/** Player base attack speed is 4; iron attacks at 0.7/s, higher tiers at 0.8/s. */
public enum ScytheTier {
    IRON(ToolMaterial.IRON, 5, -3.3f, 1),
    DIAMOND(ToolMaterial.DIAMOND, 4, -3.2f, 2),
    NETHERITE(ToolMaterial.NETHERITE, 4, -3.2f, 3),
    SUPREME(ToolMaterial.NETHERITE, 5, -3.2f, 4),
    // The vanilla player adds 1 damage and netherite adds 4.
    DEBUG(ToolMaterial.NETHERITE, 295, -3.2f, SummonRules.UNLIMITED_SLOTS);

    final ToolMaterial material;
    final int damageModifier;
    final float speedModifier;
    final int summonLimit;
    ScytheTier(ToolMaterial material, int damageModifier, float speedModifier, int summonLimit) {
        this.material = material; this.damageModifier = damageModifier;
        this.speedModifier = speedModifier; this.summonLimit = summonLimit;
    }
}

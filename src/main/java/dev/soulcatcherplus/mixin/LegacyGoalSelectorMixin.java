// SPDX-License-Identifier: MIT
package dev.soulcatcherplus.mixin;

import dev.soulcatcherplus.companion.LegacyGoals;
import java.util.Set;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = GoalSelector.class)
public abstract class LegacyGoalSelectorMixin implements LegacyGoals.Access {
    @Shadow(remap = true) @Final
    private Set<WrappedGoal> availableGoals;

    @Override public Set<WrappedGoal> soulcatcherplus$goals() { return availableGoals; }
}

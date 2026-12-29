package dev.soldragon.mixin;

import com.cazsius.solcarrot.SOLCarrotConfig;
import com.cazsius.solcarrot.tracking.*;
import dev.soldragon.Score;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value = MaxHealthHandler.class, remap = false)
public abstract class HealthMixin {
    // Replace count * fixed reward with earned hearts * 1. Carrot still owns the
    // base adjustment, HP conversion, modifier, proportional healing and removal.
    @Redirect(method = "updateFoodHPModifier", at = @At(value = "INVOKE",
            target = "Lcom/cazsius/solcarrot/tracking/ProgressInfo;milestonesAchieved()I"))
    private static int soldragon$earned(ProgressInfo info) {
        var score = Score.of(info);
        return score == null ? info.milestonesAchieved() : score.hearts();
    }

    @Redirect(method = "updateFoodHPModifier", at = @At(value = "INVOKE",
            target = "Lcom/cazsius/solcarrot/SOLCarrotConfig;getHeartsPerMilestone()I"))
    private static int soldragon$unit(Player player) {
        return Score.of(FoodList.get(player).getProgressInfo()) == null ? SOLCarrotConfig.getHeartsPerMilestone() : 1;
    }
}

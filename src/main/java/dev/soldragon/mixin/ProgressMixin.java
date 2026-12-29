package dev.soldragon.mixin;

import com.cazsius.solcarrot.SOLCarrotConfig;
import com.cazsius.solcarrot.tracking.*;
import dev.soldragon.DragonFoods;
import dev.soldragon.SpeciesRules;
import java.util.List;
import java.util.Set;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ProgressInfo.class, remap = false)
public abstract class ProgressMixin {
    @Shadow @Final @Mutable public int foodsEaten;
    @Unique private SpeciesRules.Rule soldragon$rule;

    // Filter the defensive copy. Never remove discoveries from the saved list.
    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lcom/cazsius/solcarrot/tracking/FoodList;getEatenFoods()Ljava/util/Set;"))
    private Set<FoodInstance> soldragon$normalFoods(FoodList list) {
        var foods = list.getEatenFoods();
        var data = DragonFoods.of(list);
        if (data.dietOnly()) foods.removeIf(food -> !data.includes(food.item));
        return foods;
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void soldragon$count(FoodList list, CallbackInfo ci) {
        var data = DragonFoods.of(list);
        soldragon$rule = data.rule();
        foodsEaten += data.bonusCount();
    }

    @Redirect(method = "milestonesAchieved", at = @At(value = "INVOKE",
            target = "Lcom/cazsius/solcarrot/SOLCarrotConfig;getMilestones()Ljava/util/List;"))
    private List<Integer> soldragon$steps() {
        return soldragon$rule == null ? SOLCarrotConfig.getMilestones() : soldragon$rule.thresholds();
    }

    @Redirect(method = "nextMilestone", at = @At(value = "INVOKE",
            target = "Lcom/cazsius/solcarrot/SOLCarrotConfig;milestone(I)I"))
    private int soldragon$next(int index) {
        return soldragon$rule == null ? SOLCarrotConfig.milestone(index) : soldragon$rule.thresholds().get(index);
    }

    @Redirect(method = "hasReachedMax", at = @At(value = "INVOKE",
            target = "Lcom/cazsius/solcarrot/SOLCarrotConfig;highestMilestone()I"))
    private int soldragon$last() {
        return soldragon$rule == null ? SOLCarrotConfig.highestMilestone() : soldragon$rule.thresholds().getLast();
    }
}

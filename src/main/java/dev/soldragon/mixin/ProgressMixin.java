package dev.soldragon.mixin;

import com.cazsius.solcarrot.SOLCarrotConfig;
import com.cazsius.solcarrot.tracking.*;
import dev.soldragon.DragonFoods;
import dev.soldragon.Score;
import java.util.Set;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value = ProgressInfo.class, remap = false)
public abstract class ProgressMixin implements Score.Access {
    @Shadow @Final @Mutable public int foodsEaten;
    @Unique private Score soldragon$result;
    @Override public Score soldragon$score() { return soldragon$result; }

    // Work on Carrot's defensive copy. Use the same eligibility test as its constructor.
    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lcom/cazsius/solcarrot/tracking/FoodList;getEatenFoods()Ljava/util/Set;"))
    private Set<FoodInstance> soldragon$normalFoods(FoodList list) {
        var foods = list.getEatenFoods();
        var data = DragonFoods.of(list);
        if (data.dietOnly()) foods.removeIf(food -> !data.includes(food.item));
        if (data.rule() != null && data.rule().weighted()) {
            long points = foods.stream().filter(food -> SOLCarrotConfig.shouldCount(food.item))
                    .mapToLong(food -> data.weight(food.item)).sum();
            soldragon$result = Score.calculate(data.rule(), points);
        }
        return foods;
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void soldragon$count(FoodList list, CallbackInfo ci) {
        var data = DragonFoods.of(list);
        var extra = data.discoveredExtras();
        foodsEaten += extra.size();
        if (data.rule() != null) {
            long points = soldragon$result == null ? foodsEaten :
                    soldragon$result.points() + extra.stream().mapToLong(data::weight).sum();
            soldragon$result = Score.calculate(data.rule(), points);
        }
    }

    @Inject(method = "milestonesAchieved", at = @At("HEAD"), cancellable = true)
    private void soldragon$steps(CallbackInfoReturnable<Integer> cir) {
        if (soldragon$result != null) cir.setReturnValue(soldragon$result.achieved());
    }

    @Inject(method = "nextMilestone", at = @At("HEAD"), cancellable = true)
    private void soldragon$next(CallbackInfoReturnable<Integer> cir) {
        if (soldragon$result != null) cir.setReturnValue(soldragon$result.next());
    }

    @Inject(method = "hasReachedMax", at = @At("HEAD"), cancellable = true)
    private void soldragon$last(CallbackInfoReturnable<Boolean> cir) {
        if (soldragon$result != null) cir.setReturnValue(soldragon$result.complete());
    }

    @Inject(method = "foodsUntilNextMilestone", at = @At("HEAD"), cancellable = true)
    private void soldragon$remaining(CallbackInfoReturnable<Integer> cir) {
        if (soldragon$result != null && soldragon$result.rule().weighted())
            cir.setReturnValue(soldragon$result.complete() ? 0 : soldragon$result.next() - soldragon$result.points());
    }
}

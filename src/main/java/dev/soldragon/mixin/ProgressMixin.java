package dev.soldragon.mixin;

import com.cazsius.solcarrot.tracking.FoodList;
import com.cazsius.solcarrot.tracking.ProgressInfo;
import dev.soldragon.DragonFoods;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ProgressInfo.class, remap = false)
public abstract class ProgressMixin {
    @Shadow @Final @Mutable public int foodsEaten;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void soldragon$count(FoodList list, CallbackInfo ci) {
        foodsEaten += DragonFoods.of(list).bonusCount();
    }
}

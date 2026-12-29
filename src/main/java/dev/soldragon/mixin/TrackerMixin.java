package dev.soldragon.mixin;

import com.cazsius.solcarrot.tracking.FoodList;
import com.cazsius.solcarrot.tracking.FoodTracker;
import dev.soldragon.DragonFoods;
import dev.soldragon.OriginalFood;
import dev.soldragon.Score;
import com.cazsius.solcarrot.SOLCarrotConfig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value = FoodTracker.class, remap = false)
public abstract class TrackerMixin {
    // Measure the actual delta on this event, including multiple steps and a clipped reward.
    @Redirect(method = "onFoodEaten", at = @At(value = "INVOKE",
            target = "Lcom/cazsius/solcarrot/tracking/FoodList;addFood(Lnet/minecraft/world/item/ItemStack;)Z"))
    private static boolean soldragon$discover(FoodList list, ItemStack stack, LivingEntityUseItemEvent.Finish event) {
        if (DragonFoods.of(list).rule() == null) return list.addFood(stack);
        int before = Score.of(list.getProgressInfo()).hearts();
        boolean added = list.addFood(stack);
        ((OriginalFood)event).soldragon$gain(Score.of(list.getProgressInfo()).hearts() - before);
        return added;
    }

    @Redirect(method = "onFoodEaten", at = @At(value = "INVOKE",
            target = "Lcom/cazsius/solcarrot/SOLCarrotConfig;getHeartsPerMilestone()I"))
    private static int soldragon$reward(LivingEntityUseItemEvent.Finish event) {
        int gain = ((OriginalFood)event).soldragon$gain();
        return gain < 0 ? SOLCarrotConfig.getHeartsPerMilestone() : gain;
    }

    @Redirect(method = "onFoodEaten", at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/event/entity/living/LivingEntityUseItemEvent$Finish;getItem()Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack soldragon$recover(LivingEntityUseItemEvent.Finish event) {
        var stack = event.getItem();
        if (stack.isEmpty() && event.getEntity() instanceof Player player) {
            var item = ((OriginalFood)event).soldragon$original();
            if (DragonFoods.of(FoodList.get(player)).extra(item)) return item.getDefaultInstance();
        }
        return stack;
    }
}

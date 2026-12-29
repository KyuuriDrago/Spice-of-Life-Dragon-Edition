package dev.soldragon.mixin;

import com.cazsius.solcarrot.tracking.FoodList;
import com.cazsius.solcarrot.tracking.FoodTracker;
import dev.soldragon.DragonFoods;
import dev.soldragon.OriginalFood;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value = FoodTracker.class, remap = false)
public abstract class TrackerMixin {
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

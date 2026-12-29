package dev.soldragon.mixin;

import com.cazsius.solcarrot.SOLCarrotConfig;
import com.cazsius.solcarrot.client.TooltipHandler;
import com.cazsius.solcarrot.tracking.FoodList;
import dev.soldragon.DragonFoods;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value = TooltipHandler.class, remap = false)
public abstract class TooltipMixin {
    @Inject(method = "onItemTooltip", at = @At("TAIL"))
    private static void soldragon$value(ItemTooltipEvent event, CallbackInfo ci) {
        if (event.getEntity() == null || !SOLCarrotConfig.isFoodTooltipEnabled()) return;
        var data = DragonFoods.of(FoodList.get(event.getEntity()));
        var item = event.getItemStack().getItem();
        if (data.rule() != null && data.rule().weighted() && data.includes(item)
                && (data.extra(item) || SOLCarrotConfig.shouldCount(item))) {
            event.getToolTip().add(Component.translatable("soldragon.points.value", data.weight(item))
                    .withStyle(ChatFormatting.GOLD));
        }
    }

    @Inject(method = "onItemTooltip", at = @At("HEAD"), cancellable = true)
    private static void soldragon$hideOffDiet(ItemTooltipEvent event, CallbackInfo ci) {
        if (event.getEntity() != null && !DragonFoods.of(FoodList.get(event.getEntity())).includes(event.getItemStack().getItem()))
            ci.cancel();
    }

    @Redirect(method = "onItemTooltip", at = @At(value = "INVOKE",
            target = "Lcom/cazsius/solcarrot/SOLCarrotConfig;isHearty(Lnet/minecraft/world/item/ItemStack;)Z"))
    private static boolean soldragon$hearty(ItemStack stack, ItemTooltipEvent event) {
        return SOLCarrotConfig.isHearty(stack) || (event.getEntity() != null
                && DragonFoods.of(FoodList.get(event.getEntity())).extra(stack.getItem()));
    }
}

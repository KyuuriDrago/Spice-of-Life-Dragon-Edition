package dev.soldragon.mixin;

import com.cazsius.solcarrot.tracking.FoodList;
import dev.soldragon.DragonFoods;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value = FoodList.class, remap = false)
public abstract class FoodListMixin implements DragonFoods.Access {
    @Unique private final DragonFoods soldragon$data = new DragonFoods();
    @Shadow public abstract void invalidateProgressInfo();

    @Override public DragonFoods soldragon$history() { return soldragon$data; }

    @Inject(method = "get", at = @At("RETURN"))
    private static void soldragon$bind(Player player, CallbackInfoReturnable<FoodList> cir) {
        var list = cir.getReturnValue();
        DragonFoods.of(list).bind(player, list);
    }

    @Inject(method = "addFood", at = @At("HEAD"), cancellable = true)
    private void soldragon$add(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (soldragon$data.extra(stack.getItem())) {
            boolean added = soldragon$data.record(stack.getItem());
            if (added) invalidateProgressInfo();
            cir.setReturnValue(added);
        }
    }

    // Carrot Edition still records normal food IDs, but off-diet discoveries
    // should not trigger the new-food celebration in this form.
    @Inject(method = "addFood", at = @At("RETURN"), cancellable = true)
    private void soldragon$feedback(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && !soldragon$data.includes(stack.getItem())) cir.setReturnValue(false);
    }

    @Inject(method = "hasEaten(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void soldragon$has(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (soldragon$data.extra(stack.getItem())) cir.setReturnValue(soldragon$data.eaten(stack.getItem()));
    }

    @Inject(method = "clearFood", at = @At("HEAD"))
    private void soldragon$clear(CallbackInfo ci) { soldragon$data.clear(); }

    @Inject(method = "serializeNBT(Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/nbt/CompoundTag;",
            at = @At("RETURN"))
    private void soldragon$save(HolderLookup.Provider provider, CallbackInfoReturnable<CompoundTag> cir) {
        soldragon$data.write(cir.getReturnValue());
    }

    @Inject(method = "deserializeNBT(Lnet/minecraft/core/HolderLookup$Provider;Lnet/minecraft/nbt/CompoundTag;)V",
            at = @At("RETURN"))
    private void soldragon$load(HolderLookup.Provider provider, CompoundTag root, CallbackInfo ci) {
        soldragon$data.read(root);
    }
}

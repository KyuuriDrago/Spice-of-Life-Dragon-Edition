package dev.soldragon.mixin;

import dev.soldragon.OriginalFood;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// A listener can consume the event stack before Carrot Edition reads it.
// Save just its identity. Never change the event, result stack or inventory.
@Mixin(value = LivingEntityUseItemEvent.Finish.class, remap = false)
public abstract class FinishMixin implements OriginalFood {
    @Unique private Item soldragon$item;
    @Unique private int soldragon$hearts = -1;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void soldragon$capture(LivingEntity entity, ItemStack stack, int duration,
                                    ItemStack result, CallbackInfo ci) {
        soldragon$item = stack.getItem();
    }

    @Override public Item soldragon$original() { return soldragon$item; }
    @Override public void soldragon$gain(int hearts) { soldragon$hearts = hearts; }
    @Override public int soldragon$gain() { return soldragon$hearts; }
}

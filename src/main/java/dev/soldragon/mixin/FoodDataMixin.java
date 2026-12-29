package dev.soldragon.mixin;

import com.cazsius.solcarrot.tracking.FoodList;
import dev.soldragon.DragonFoods;
import java.util.List;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.cazsius.solcarrot.client.gui.FoodData", remap = false)
public abstract class FoodDataMixin {
    @Shadow @Final public List<Item> validFoods;
    @Shadow @Final public List<Item> eatenFoods;
    @Shadow @Final public List<Item> uneatenFoods;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void soldragon$book(FoodList list, CallbackInfo ci) {
        var data = DragonFoods.of(list);
        for (Item item : data.bookEntries()) {
            validFoods.add(item);
            (data.eaten(item) ? eatenFoods : uneatenFoods).add(item);
        }
    }
}

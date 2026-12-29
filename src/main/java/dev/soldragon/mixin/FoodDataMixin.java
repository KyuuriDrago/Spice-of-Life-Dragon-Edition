package dev.soldragon.mixin;

import com.cazsius.solcarrot.tracking.FoodList;
import dev.soldragon.DragonFoods;
import dev.soldragon.BookContext;
import dev.soldragon.Score;
import com.cazsius.solcarrot.tracking.ProgressInfo;
import java.util.List;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.cazsius.solcarrot.client.gui.FoodData", remap = false)
public abstract class FoodDataMixin implements BookContext {
    @Shadow @Final public FoodList foodList;
    @Shadow @Final public ProgressInfo progressInfo;

    @Override public DragonFoods soldragon$foods() { return DragonFoods.of(foodList); }
    @Override public Score soldragon$score() { return Score.of(progressInfo); }

    @Shadow @Final public List<Item> validFoods;
    @Shadow @Final public List<Item> eatenFoods;
    @Shadow @Final public List<Item> uneatenFoods;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void soldragon$book(FoodList list, CallbackInfo ci) {
        var data = DragonFoods.of(list);
        if (data.dietOnly()) {
            validFoods.removeIf(item -> !data.includes(item));
            eatenFoods.removeIf(item -> !data.includes(item));
            uneatenFoods.removeIf(item -> !data.includes(item));
        }
        for (Item item : data.bookEntries()) {
            validFoods.add(item);
            (data.eaten(item) ? eatenFoods : uneatenFoods).add(item);
        }
    }
}

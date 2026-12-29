package dev.soldragon.mixin;

import com.cazsius.solcarrot.client.FoodItems;
import com.cazsius.solcarrot.tracking.FoodInstance;
import com.cazsius.solcarrot.tracking.FoodList;
import dev.soldragon.BookContext;
import dev.soldragon.DragonFoods;
import java.awt.Rectangle;
import java.util.List;
import java.util.Set;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(targets = "com.cazsius.solcarrot.client.gui.ConfigInfoPage", remap = false)
public abstract class ConfigInfoMixin {
    // Use the same food universe as the book when computing low-nutrition and blocked counts.
    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lcom/cazsius/solcarrot/client/FoodItems;getAllFoods()Ljava/util/List;"))
    private List<Item> soldragon$allowed(@Coerce Object book, Rectangle frame) {
        return ((BookContext)book).soldragon$foods().catalog(FoodItems.getAllFoods(), true);
    }

    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lcom/cazsius/solcarrot/client/FoodItems;getAllFoodsIgnoringBlacklist()Ljava/util/List;"))
    private List<Item> soldragon$all(@Coerce Object book, Rectangle frame) {
        return ((BookContext)book).soldragon$foods().catalog(FoodItems.getAllFoodsIgnoringBlacklist(), false);
    }

    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lcom/cazsius/solcarrot/tracking/FoodList;getEatenFoods()Ljava/util/Set;"))
    private Set<FoodInstance> soldragon$normalFoods(FoodList list) {
        var foods = list.getEatenFoods();
        var data = DragonFoods.of(list);
        foods.removeIf(food -> !data.includes(food.item) || data.extra(food.item));
        return foods;
    }
}

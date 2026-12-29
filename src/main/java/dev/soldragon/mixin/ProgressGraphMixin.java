package dev.soldragon.mixin;

import com.cazsius.solcarrot.SOLCarrotConfig;
import dev.soldragon.BookContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(targets = "com.cazsius.solcarrot.client.gui.ProgressGraph", remap = false)
public abstract class ProgressGraphMixin {
    // All other graph values already come from the player's ProgressInfo.
    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lcom/cazsius/solcarrot/SOLCarrotConfig;milestone(I)I"))
    private int soldragon$previous(int index, @Coerce Object book, int x, int y) {
        var rule = ((BookContext)book).soldragon$foods().rule();
        return rule == null ? SOLCarrotConfig.milestone(index) : rule.thresholds().get(index);
    }
}

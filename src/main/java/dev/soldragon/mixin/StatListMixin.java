package dev.soldragon.mixin;

import com.cazsius.solcarrot.lib.Localization;
import dev.soldragon.BookContext;
import java.awt.Rectangle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(targets = "com.cazsius.solcarrot.client.gui.StatListPage", remap = false)
public abstract class StatListMixin {
    @Redirect(method = "<init>", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lcom/cazsius/solcarrot/client/gui/StatListPage;fraction(II)Ljava/lang/String;"))
    private String soldragon$hearts(@Coerce Object page, int gained, int maximum, @Coerce Object book, Rectangle frame) {
        var score = ((BookContext)book).soldragon$score();
        if (score != null) {
            gained = score.hearts();
            maximum = score.rule().maximum();
        }
        return Localization.localized("gui", "food_book.fraction", gained, maximum);
    }
}

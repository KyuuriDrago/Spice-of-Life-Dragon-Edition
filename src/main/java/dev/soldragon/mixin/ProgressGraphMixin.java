package dev.soldragon.mixin;

import com.cazsius.solcarrot.SOLCarrotConfig;
import com.cazsius.solcarrot.lib.Localization;
import com.cazsius.solcarrot.tracking.ProgressInfo;
import dev.soldragon.Score;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(targets = "com.cazsius.solcarrot.client.gui.ProgressGraph", remap = false)
public abstract class ProgressGraphMixin {
    @Unique private Score soldragon$state;

    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lcom/cazsius/solcarrot/tracking/ProgressInfo;milestonesAchieved()I"))
    private int soldragon$bind(ProgressInfo info) {
        soldragon$state = Score.of(info);
        return info.milestonesAchieved();
    }

    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lcom/cazsius/solcarrot/SOLCarrotConfig;milestone(I)I"))
    private int soldragon$previous(int index) {
        return soldragon$state == null ? SOLCarrotConfig.milestone(index) : soldragon$state.rule().thresholds().get(index);
    }

    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lcom/cazsius/solcarrot/SOLCarrotConfig;getMilestoneCount()I"))
    private int soldragon$count() {
        return soldragon$state == null ? SOLCarrotConfig.getMilestoneCount() : soldragon$state.rule().thresholds().size();
    }

    @Redirect(method = "addHeartsView", at = @At(value = "INVOKE",
            target = "Lcom/cazsius/solcarrot/SOLCarrotConfig;getHeartsPerMilestone()I"))
    private int soldragon$reward(int x, int y, boolean previous) {
        return soldragon$state == null ? SOLCarrotConfig.getHeartsPerMilestone() :
                soldragon$state.rule().reward(soldragon$state.achieved() - (previous ? 1 : 0));
    }

    @Unique private boolean soldragon$weighted() {
        return soldragon$state != null && soldragon$state.rule().weighted();
    }

    @Redirect(method = "<init>", at = @At(value = "FIELD",
            target = "Lcom/cazsius/solcarrot/tracking/ProgressInfo;foodsEaten:I"))
    private int soldragon$points(ProgressInfo info) {
        return soldragon$weighted() ? soldragon$state.points() : info.foodsEaten;
    }

    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/util/List;size()I"))
    private int soldragon$available(List<Item> items) {
        if (!soldragon$weighted()) return items.size();
        long total = items.stream().mapToLong(item ->
                soldragon$state.rule().weight(BuiltInRegistries.ITEM.getKey(item).toString())).sum();
        return (int)Math.min(total, Integer.MAX_VALUE);
    }

    // Only the graph changes units. StatListPage and the food lists keep real item counts.
    @ModifyArg(method = "<init>", index = 0, at = @At(value = "INVOKE", ordinal = 1,
            target = "Lcom/cazsius/solcarrot/client/gui/elements/UILabel;<init>(Ljava/lang/String;)V"))
    private String soldragon$units(String number) {
        return soldragon$weighted() ? Component.translatable("soldragon.points.label", number).getString() : number;
    }

    @Redirect(method = "<init>", at = @At(value = "INVOKE",
            target = "Lcom/cazsius/solcarrot/lib/Localization;localized(Ljava/lang/String;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;"))
    private String soldragon$tooltip(String category, String key, Object[] args) {
        if (soldragon$weighted() && key.startsWith("food_book.stats.tooltip.") && args.length == 1)
            return Component.translatable("soldragon.points." + key.substring(key.lastIndexOf('.') + 1), args).getString();
        return Localization.localized(category, key, args);
    }
}

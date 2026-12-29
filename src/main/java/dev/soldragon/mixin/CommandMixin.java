package dev.soldragon.mixin;

import com.cazsius.solcarrot.command.FoodListCommand;
import com.cazsius.solcarrot.tracking.FoodList;
import com.mojang.brigadier.context.CommandContext;
import dev.soldragon.Score;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value = FoodListCommand.class, remap = false)
public abstract class CommandMixin {
    @Shadow static MutableComponent localizedComponent(String key, Object... args) { throw new AssertionError(); }

    @Redirect(method = "showFoodListSize", at = @At(value = "INVOKE",
            target = "Lcom/cazsius/solcarrot/command/FoodListCommand;localizedComponent(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"))
    private static MutableComponent soldragon$points(String key, Object[] args,
            CommandContext<CommandSourceStack> context, Player player) {
        var score = Score.of(FoodList.get(player).getProgressInfo());
        if (score == null || !score.rule().weighted()) return localizedComponent(key, args);
        return score.complete() ? Component.translatable("soldragon.points.complete", score.points())
                : Component.translatable("soldragon.points.next", score.points(), score.next());
    }
}

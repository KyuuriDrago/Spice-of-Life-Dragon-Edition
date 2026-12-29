package dev.soldragon;

import com.cazsius.solcarrot.tracking.CapabilityHandler;
import com.cazsius.solcarrot.tracking.FoodList;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@Mod("soldragon")
public final class DragonEdition {
    public DragonEdition() {
        NeoForge.EVENT_BUS.addListener(this::checkForm);
        NeoForge.EVENT_BUS.addListener(this::reload);
    }

    // Species can change through commands, altars or other mods. No diet scan
    // or network traffic on steady ticks. Carrot Edition owns all HP changes.
    private void checkForm(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.connection != null
                && DragonFoods.of(FoodList.get(player)).takeChange()) {
            CapabilityHandler.syncFoodList(player);
        }
    }

    private void reload(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) return;
        for (var player : event.getPlayerList().getPlayers()) {
            FoodList.get(player).invalidateProgressInfo();
            CapabilityHandler.syncFoodList(player);
        }
    }
}

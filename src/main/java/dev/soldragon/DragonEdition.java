package dev.soldragon;

import com.cazsius.solcarrot.tracking.CapabilityHandler;
import com.cazsius.solcarrot.tracking.FoodList;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

@Mod("soldragon")
public final class DragonEdition {
    public DragonEdition(ModContainer mod, IEventBus bus) {
        mod.registerConfig(ModConfig.Type.SERVER, SpeciesRules.SPEC);
        bus.addListener(this::configure);
        bus.addListener(this::network);
        NeoForge.EVENT_BUS.addListener(this::checkForm);
        NeoForge.EVENT_BUS.addListener(this::reload);
    }

    // NeoForge syncs SERVER config on join. Push changes during play as well.
    private record RuleSync(List<String> rows, List<String> weights) implements CustomPacketPayload {
        static final Type<RuleSync> ID = new Type<>(ResourceLocation.fromNamespaceAndPath("soldragon", "rules"));
        private static final StreamCodec<ByteBuf, List<String>> STRINGS = ByteBufCodecs.STRING_UTF8
                .apply(ByteBufCodecs.list());
        static final StreamCodec<ByteBuf, RuleSync> CODEC = StreamCodec.composite(
                STRINGS, RuleSync::rows, STRINGS, RuleSync::weights, RuleSync::new);
        @Override public Type<RuleSync> type() { return ID; }
    }

    private void network(RegisterPayloadHandlersEvent event) {
        event.registrar("1.2").playToClient(RuleSync.ID, RuleSync.CODEC, (packet, context) -> {
            if (ServerLifecycleHooks.getCurrentServer() == null) SpeciesRules.apply(packet.rows(), packet.weights());
            FoodList.get(context.player()).invalidateProgressInfo();
        });
    }

    private void configure(ModConfigEvent event) {
        if (event.getConfig().getSpec() != SpeciesRules.SPEC) return;
        if (event instanceof ModConfigEvent.Unloading) {
            SpeciesRules.apply(List.of(), List.of());
            return;
        }
        var packet = new RuleSync(SpeciesRules.configuredRows(), SpeciesRules.configuredWeights());
        var server = ServerLifecycleHooks.getCurrentServer();
        if (event instanceof ModConfigEvent.Reloading && server != null) {
            server.execute(() -> {
                if (!SpeciesRules.SPEC.isLoaded() || !server.isRunning()) return;
                SpeciesRules.apply(packet.rows(), packet.weights());
                for (var player : server.getPlayerList().getPlayers()) {
                    player.connection.send(packet);
                    refresh(player);
                }
            });
        } else SpeciesRules.apply(packet.rows(), packet.weights());
    }

    private void checkForm(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.connection != null
                && DragonFoods.of(FoodList.get(player)).takeChange()) {
            CapabilityHandler.syncFoodList(player);
        }
    }

    private static void refresh(ServerPlayer player) {
        FoodList.get(player).invalidateProgressInfo();
        CapabilityHandler.syncFoodList(player);
    }

    private void reload(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) return;
        SpeciesRules.validateCounts();
        event.getPlayerList().getPlayers().forEach(DragonEdition::refresh);
    }
}

package me.stoto.combat_tweaks.prone;

import me.stoto.combat_tweaks.config.CombatTweaksConfig;
import me.stoto.combat_tweaks.data.ProneAccess;
import me.stoto.combat_tweaks.network.ProneSyncPayload;
import me.stoto.combat_tweaks.network.TogglePronePayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Szerveroldali fekvés / kúszás: a kliens kérésére átváltja a nem perzisztens fekvés-jelzőt, automatikusan kilép
 * belőle (vízbe lépés, jármű, alvás, repülés, halál, kikapcsolt funkció), és szinkronizálja a környezetnek.
 * A tényleges pózt a PlayerMixin állítja be.
 */
public final class ProneManager {

    private ProneManager() {
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(TogglePronePayload.TYPE,
                (payload, context) -> toggle(context.player()));
        ServerTickEvents.END_SERVER_TICK.register(ProneManager::onServerTick);
        // Aki később kerül a fekvő játékos látókörébe, az is megkapja az állapotot
        EntityTrackingEvents.START_TRACKING.register((entity, viewer) -> {
            if (entity instanceof ServerPlayer tracked && isProne(tracked)) {
                ServerPlayNetworking.send(viewer, new ProneSyncPayload(tracked.getId(), true));
            }
        });
    }

    private static boolean isProne(ServerPlayer player) {
        return ((ProneAccess) player).combat_tweaks$isProne();
    }

    private static void setProne(ServerPlayer player, boolean prone) {
        ((ProneAccess) player).combat_tweaks$setProne(prone);
        ProneSyncPayload payload = new ProneSyncPayload(player.getId(), prone);
        ServerPlayNetworking.send(player, payload);
        for (ServerPlayer viewer : PlayerLookup.tracking(player)) {
            ServerPlayNetworking.send(viewer, payload);
        }
        player.refreshDimensions();
    }

    private static void toggle(ServerPlayer player) {
        if (isProne(player)) {
            setProne(player, false);
        } else if (CombatTweaksConfig.get().proneEnabled && !mustStand(player)) {
            setProne(player, true);
        }
    }

    /** Igaz, ha a játékos jelenlegi állapotában nem lehet (vagy nem szabad tovább) fekvő pózban. */
    private static boolean mustStand(ServerPlayer player) {
        return !player.isAlive() || player.isSpectator() || player.isPassenger() || player.isSleeping()
                || player.isFallFlying() || player.isInWater() || player.getAbilities().flying;
    }

    private static void onServerTick(MinecraftServer server) {
        boolean enabled = CombatTweaksConfig.get().proneEnabled;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (isProne(player) && (!enabled || mustStand(player))) {
                setProne(player, false);
            }
        }
    }
}

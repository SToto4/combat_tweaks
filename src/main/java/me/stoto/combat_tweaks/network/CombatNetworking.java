package me.stoto.combat_tweaks.network;

import me.stoto.combat_tweaks.config.CombatTweaksConfig;
import me.stoto.combat_tweaks.data.CombatAttachments;
import me.stoto.combat_tweaks.data.StaminaData;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class CombatNetworking {

    private CombatNetworking() {
    }

    /** A payload típusokat mindkét oldalon regisztrálni kell (a közös entrypointból hívjuk). */
    public static void registerPayloads() {
        PayloadTypeRegistry.clientboundPlay().register(StaminaSyncPayload.TYPE, StaminaSyncPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ServerFeaturesPayload.TYPE, ServerFeaturesPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(DodgeRequestPayload.TYPE, DodgeRequestPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(ProneSyncPayload.TYPE, ProneSyncPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(TogglePronePayload.TYPE, TogglePronePayload.CODEC);
    }

    /**
     * Elküldi a kliensnek a szerver konfigjából a kliensoldali funkciók kapcsolóit. Ha később lesz konfig-újratöltés,
     * ezt kell meghívni minden játékosra.
     */
    public static void sendFeatures(ServerPlayer player) {
        ServerPlayNetworking.send(player,
                new ServerFeaturesPayload(CombatTweaksConfig.get().swingThroughGrassEnabled));
    }

    /** Belépéskor: az állóképesség és a funkciókapcsolók szinkronja. */
    public static void onJoin(ServerPlayer player) {
        forceSync(player);
        sendFeatures(player);
    }

    /**
     * Elküldi az állóképességet a kliensnek, de csak ha a kerekített érték vagy a maximum az utolsó szinkron
     * óta változott (vagy force esetén). Változatlan állapotnál nem allokál és nem küld.
     */
    public static void syncStamina(ServerPlayer player, StaminaData data, int max, boolean force) {
        int stamina = Math.round(data.stamina);
        boolean parryActive = player.level().getGameTime() < data.parryBuffUntilTick;
        int parry = parryActive ? 1 : 0;
        if (!force && stamina == data.syncedStamina && max == data.syncedMax && parry == data.syncedParry) {
            return;
        }
        data.syncedStamina = stamina;
        data.syncedMax = max;
        data.syncedParry = parry;
        ServerPlayNetworking.send(player, new StaminaSyncPayload(stamina, max, parryActive));
    }

    public static void forceSync(ServerPlayer player) {
        StaminaData data = CombatAttachments.stamina(player);
        syncStamina(player, data, CombatTweaksConfig.get().maxStamina, true);
    }
}

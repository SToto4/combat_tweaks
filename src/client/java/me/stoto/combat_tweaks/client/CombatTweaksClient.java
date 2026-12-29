package me.stoto.combat_tweaks.client;

import me.stoto.combat_tweaks.client.config.CombatTweaksClientConfig;
import me.stoto.combat_tweaks.client.hud.StaminaHud;
import me.stoto.combat_tweaks.client.input.DodgeInput;
import me.stoto.combat_tweaks.network.StaminaSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class CombatTweaksClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        CombatTweaksClientConfig.load();

        ClientPlayNetworking.registerGlobalReceiver(StaminaSyncPayload.TYPE,
                (payload, context) -> ClientStaminaState.apply(payload));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientStaminaState.reset());

        StaminaHud.register();
        DodgeInput.register();
    }
}

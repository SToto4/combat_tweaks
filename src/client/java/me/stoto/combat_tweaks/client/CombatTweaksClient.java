package me.stoto.combat_tweaks.client;

import me.stoto.combat_tweaks.client.config.CombatTweaksClientConfig;
import me.stoto.combat_tweaks.client.hud.StaminaHud;
import me.stoto.combat_tweaks.client.input.DodgeInput;
import me.stoto.combat_tweaks.client.input.ProneInput;
import me.stoto.combat_tweaks.client.input.SwingThroughGrass;
import me.stoto.combat_tweaks.network.ServerFeaturesPayload;
import me.stoto.combat_tweaks.network.StaminaSyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.player.LocalPlayer;

public class CombatTweaksClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        CombatTweaksClientConfig.load();

        ClientPlayNetworking.registerGlobalReceiver(StaminaSyncPayload.TYPE,
                (payload, context) -> ClientStaminaState.apply(payload));
        ClientPlayNetworking.registerGlobalReceiver(ServerFeaturesPayload.TYPE,
                (payload, context) -> ClientServerFeatures.apply(payload));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            ClientStaminaState.reset();
            ClientServerFeatures.reset();
        });

        // Már futó sprintet is megszakítunk 0 állóképességnél (a mixin csak az új sprint indítását és az ugrást tiltja)
        ClientTickEvents.START_CLIENT_TICK.register(minecraft -> {
            LocalPlayer player = minecraft.player;
            if (player != null && player.isSprinting() && ClientStaminaState.isEmpty()
                    && !player.isCreative() && !player.isSpectator()) {
                player.setSprinting(false);
            }
        });

        StaminaHud.register();
        DodgeInput.register();
        ProneInput.register();
        SwingThroughGrass.register();
    }
}

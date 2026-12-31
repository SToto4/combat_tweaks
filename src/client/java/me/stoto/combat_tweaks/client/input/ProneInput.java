package me.stoto.combat_tweaks.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import me.stoto.combat_tweaks.data.ProneAccess;
import me.stoto.combat_tweaks.network.ProneSyncPayload;
import me.stoto.combat_tweaks.network.TogglePronePayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/**
 * A fekvés / kúszás gombja (alapértelmezés: C). Nyomásra kéri a szervert az átváltásra, a szerver az állapotot
 * visszaküldi (ProneSyncPayload), a pózt a PlayerMixin számolja.
 */
public final class ProneInput {

    private static KeyMapping proneKey;

    private ProneInput() {
    }

    /** A DodgeInput.register() után hívandó, mert a billentyű-kategóriát az hozza létre. */
    public static void register() {
        proneKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.combat_tweaks.prone", InputConstants.KEY_C, DodgeInput.category()));

        ClientPlayNetworking.registerGlobalReceiver(ProneSyncPayload.TYPE, (payload, context) -> {
            Entity entity = context.client().level == null ? null : context.client().level.getEntity(payload.entityId());
            if (entity instanceof ProneAccess access) {
                access.combat_tweaks$setProne(payload.prone());
                entity.refreshDimensions();
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(ProneInput::tick);
    }

    private static void tick(Minecraft minecraft) {
        // A gombnyomásokat mindig fogyasztjuk, hogy menüben vagy mod nélküli szerveren se halmozódjanak fel
        while (proneKey.consumeClick()) {
            if (minecraft.player != null && ClientPlayNetworking.canSend(TogglePronePayload.TYPE)) {
                ClientPlayNetworking.send(TogglePronePayload.INSTANCE);
            }
        }
    }
}

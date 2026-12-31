package me.stoto.combat_tweaks.client.input;

import me.stoto.combat_tweaks.CombatTweaksMod;
import me.stoto.combat_tweaks.network.DodgeRequestPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Input;
import com.mojang.blaze3d.platform.InputConstants;
/**
 * A kitérés gombja (alapértelmezés: V). A Controls menüben billentyűre és egérgombra is átállítható.
 * Nyomásra a mozgási irányt elküldi a szervernek, ami eldönti, hogy a kitérés megtörténik-e.
 */
public final class DodgeInput {

    private static KeyMapping dodgeKey;
    private static KeyMapping.Category category;

    /** A mod közös billentyű-kategóriája (a DodgeInput.register() után érhető el). */
    public static KeyMapping.Category category() {
        return category;
    }

    private DodgeInput() {
    }

    public static void register() {
        category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(CombatTweaksMod.MOD_ID, "combat"));
        dodgeKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.combat_tweaks.dodge", InputConstants.KEY_V, category));

        ClientTickEvents.END_CLIENT_TICK.register(DodgeInput::tick);
    }

    private static void tick(Minecraft minecraft) {
        // A gombnyomásokat mindig fogyasztjuk, hogy menüben vagy szerveren mod nélkül se halmozódjanak fel
        while (dodgeKey.consumeClick()) {
            LocalPlayer player = minecraft.player;
            if (player == null || !ClientPlayNetworking.canSend(DodgeRequestPayload.TYPE)) {
                continue;
            }
            Input keys = player.input.keyPresses;
            int forward = (keys.forward() ? 1 : 0) - (keys.backward() ? 1 : 0);
            int strafe = (keys.right() ? 1 : 0) - (keys.left() ? 1 : 0);
            ClientPlayNetworking.send(new DodgeRequestPayload(forward, strafe));
        }
    }
}

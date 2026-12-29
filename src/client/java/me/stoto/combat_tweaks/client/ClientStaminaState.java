package me.stoto.combat_tweaks.client;

import me.stoto.combat_tweaks.network.StaminaSyncPayload;

/** A szervertől kapott állóképesség a HUD számára. Csak a kliens szálról olvassuk és írjuk. */
public final class ClientStaminaState {

    private static int stamina = 100;
    private static int max = 100;
    /** Igaz, ha a szerver már küldött állapotot (a mod szerveroldalon is megvan). */
    private static boolean received = false;

    private ClientStaminaState() {
    }

    public static void apply(StaminaSyncPayload payload) {
        max = Math.max(1, payload.max());
        stamina = Math.max(0, Math.min(max, payload.stamina()));
        received = true;
    }

    public static void reset() {
        stamina = 100;
        max = 100;
        received = false;
    }

    public static boolean received() {
        return received;
    }

    public static boolean isFull() {
        return stamina >= max;
    }

    /** Az állóképesség aránya 0..1 között. */
    public static float fraction() {
        return stamina / (float) max;
    }
}

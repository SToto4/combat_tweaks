package me.stoto.combat_tweaks.client;

import me.stoto.combat_tweaks.network.StaminaSyncPayload;

/** A szervertől kapott állóképesség a HUD számára. Csak a kliens szálról olvassuk és írjuk. */
public final class ClientStaminaState {

    private static int stamina = 100;
    private static int max = 100;
    /** Igaz, amíg a tökéletes hárítás jutalma tart (a HUD ilyenkor arany és teli staminánál is látszik). */
    private static boolean parryActive = false;
    /** Igaz, ha a szerver már küldött állapotot (a mod szerveroldalon is megvan). */
    private static boolean received = false;

    private ClientStaminaState() {
    }

    public static void apply(StaminaSyncPayload payload) {
        max = Math.max(1, payload.max());
        stamina = Math.max(0, Math.min(max, payload.stamina()));
        parryActive = payload.parryActive();
        received = true;
    }

    public static void reset() {
        stamina = 100;
        max = 100;
        parryActive = false;
        received = false;
    }

    public static boolean parryActive() {
        return parryActive;
    }

    public static boolean received() {
        return received;
    }

    /** Igaz, ha a szerver jelezte, hogy az állóképesség elfogyott (a szerver csak bekapcsolt funkciónál szinkronizál). */
    public static boolean isEmpty() {
        return received && stamina <= 0;
    }

    public static boolean isFull() {
        return stamina >= max;
    }

    /** Az állóképesség aránya 0..1 között. */
    public static float fraction() {
        return stamina / (float) max;
    }
}

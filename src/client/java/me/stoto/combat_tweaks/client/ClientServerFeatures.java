package me.stoto.combat_tweaks.client;

import me.stoto.combat_tweaks.network.ServerFeaturesPayload;

/**
 * A szerver konfigjából kapott kapcsolók a kliensoldali funkciókhoz. Belépésig (és mod nélküli szerveren
 * mindig) minden kapcsoló kikapcsolt. Csak a kliens szálról olvassuk és írjuk.
 */
public final class ClientServerFeatures {

    private static boolean swingThroughGrass = false;

    private ClientServerFeatures() {
    }

    public static void apply(ServerFeaturesPayload payload) {
        swingThroughGrass = payload.swingThroughGrass();
    }

    public static void reset() {
        swingThroughGrass = false;
    }

    public static boolean swingThroughGrass() {
        return swingThroughGrass;
    }
}

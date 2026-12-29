package me.stoto.combat_tweaks.network;

import me.stoto.combat_tweaks.CombatTweaksMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * A szerver konfigjából a kliensnek fontos kapcsolók. Belépéskor megy ki. A kliens mindaddig kikapcsoltnak
 * tekinti a funkciókat, amíg ezt meg nem kapja (pl. mod nélküli szerveren).
 *
 * @param swingThroughGrass engedélyezett-e az átsuhintás a magas füvön (kliensoldali döntés, a szerver kapcsolója)
 */
public record ServerFeaturesPayload(boolean swingThroughGrass) implements CustomPacketPayload {

    public static final Type<ServerFeaturesPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(CombatTweaksMod.MOD_ID, "server_features"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ServerFeaturesPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, ServerFeaturesPayload::swingThroughGrass,
                    ServerFeaturesPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

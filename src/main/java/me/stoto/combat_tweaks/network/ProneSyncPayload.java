package me.stoto.combat_tweaks.network;

import me.stoto.combat_tweaks.CombatTweaksMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Egy játékos fekvés-állapota (a saját játékosnak és a körülötte lévőknek is), hogy a kliensoldali pózszámítás
 * ugyanazt az eredményt adja, mint a szerveren.
 *
 * @param entityId a játékos entitás azonosítója
 * @param prone    igaz, ha a játékos fekszik
 */
public record ProneSyncPayload(int entityId, boolean prone) implements CustomPacketPayload {

    public static final Type<ProneSyncPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(CombatTweaksMod.MOD_ID, "prone_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ProneSyncPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, ProneSyncPayload::entityId,
                    ByteBufCodecs.BOOL, ProneSyncPayload::prone,
                    ProneSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

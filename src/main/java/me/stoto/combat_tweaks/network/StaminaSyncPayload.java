package me.stoto.combat_tweaks.network;

import me.stoto.combat_tweaks.CombatTweaksMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * A kliens HUD-jának szükséges állóképesség-állapot. A maximumot a szerver küldi, mert a szerver konfigja
 * a kliensen nem ismert.
 *
 * @param stamina     a kerekített aktuális állóképesség
 * @param max         a kerekített maximum (maxStamina)
 * @param parryActive igaz, amíg a tökéletes hárítás jutalma (gyorsabb visszatöltés, riposte) tart: a HUD ilyenkor arany
 */
public record StaminaSyncPayload(int stamina, int max, boolean parryActive) implements CustomPacketPayload {

    public static final Type<StaminaSyncPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(CombatTweaksMod.MOD_ID, "stamina_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StaminaSyncPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, StaminaSyncPayload::stamina,
                    ByteBufCodecs.VAR_INT, StaminaSyncPayload::max,
                    ByteBufCodecs.BOOL, StaminaSyncPayload::parryActive,
                    StaminaSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

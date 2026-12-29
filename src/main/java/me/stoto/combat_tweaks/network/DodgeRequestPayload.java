package me.stoto.combat_tweaks.network;

import me.stoto.combat_tweaks.CombatTweaksMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * A kliens kéri a kitérést. A szerver mindent újraellenőriz (engedélyezés, várakozási idő, állóképesség),
 * a kérés csak a mozgási szándékot jelzi.
 *
 * @param forward előre (+1) vagy hátra (-1) gomb, 0 ha egyik sem (vagy mindkettő); a szerver -1..1 közé szorítja
 * @param strafe  jobbra (+1) vagy balra (-1) gomb, 0 ha egyik sem (vagy mindkettő); a szerver -1..1 közé szorítja
 */
public record DodgeRequestPayload(int forward, int strafe) implements CustomPacketPayload {

    public static final Type<DodgeRequestPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(CombatTweaksMod.MOD_ID, "dodge_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DodgeRequestPayload> CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.INT, DodgeRequestPayload::forward,
                    ByteBufCodecs.INT, DodgeRequestPayload::strafe,
                    DodgeRequestPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

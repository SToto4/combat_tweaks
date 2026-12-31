package me.stoto.combat_tweaks.network;

import me.stoto.combat_tweaks.CombatTweaksMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** A kliens kéri a fekvés / kúszás átváltását. A szerver minden feltételt újraellenőriz. */
public record TogglePronePayload() implements CustomPacketPayload {

    public static final TogglePronePayload INSTANCE = new TogglePronePayload();

    public static final Type<TogglePronePayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(CombatTweaksMod.MOD_ID, "toggle_prone"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TogglePronePayload> CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

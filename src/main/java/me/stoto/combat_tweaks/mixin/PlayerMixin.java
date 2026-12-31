package me.stoto.combat_tweaks.mixin;

import me.stoto.combat_tweaks.data.ProneAccess;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fekvő / kúszó póz: ha a játékosnál a fekvés-jelző be van kapcsolva, a vanília pózszámítás végén
 * SWIMMING pózra állítjuk (1 blokk magas hitbox, kúszó animáció). Kliensen és szerveren is lefut.
 */
@Mixin(Player.class)
public abstract class PlayerMixin implements ProneAccess {

    @Unique
    private boolean combat_tweaks$prone;

    @Override
    public boolean combat_tweaks$isProne() {
        return combat_tweaks$prone;
    }

    @Override
    public void combat_tweaks$setProne(boolean prone) {
        this.combat_tweaks$prone = prone;
    }

    @Inject(method = "updatePlayerPose", at = @At("TAIL"))
    private void combat_tweaks$applyProne(CallbackInfo ci) {
        if (!combat_tweaks$prone) {
            return;
        }
        Player self = (Player) (Object) this;
        if (self.isSpectator() || self.isPassenger() || self.isSleeping() || self.isFallFlying()
                || self.getAbilities().flying) {
            return;
        }
        self.setPose(Pose.SWIMMING);
    }
}

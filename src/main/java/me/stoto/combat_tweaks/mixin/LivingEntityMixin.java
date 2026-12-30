package me.stoto.combat_tweaks.mixin;

import me.stoto.combat_tweaks.parry.ParryManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * Tökéletes hárítás: a vanília LivingEntity.applyItemBlocking adja meg, hogy a pajzs ténylegesen hárított-e egy
 * találatot (a szögellenőrzéssel, a kikerülő sebzéstípusokkal és a tiltott pajzzsal együtt). Két szűk hook, nem
 * írja át a metódust: az elején megmérjük, mióta aktív a pajzs (a hárítás a pajzs letiltását is okozhatja, ezért
 * nem a végén), a végén pedig, ha volt hárítás, szólunk a ParryManagernek. Az alcohol_mod ugyanebbe az osztályba
 * is nyúl, de más metódusba, a hookok nem zavarják egymást.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    /** A pajzs aktiválása óta eltelt tickek az éppen futó blokkolás-ellenőrzés elején, vagy -1. */
    @Unique
    private int combat_tweaks$parryActiveTicks = -1;

    @Inject(method = "applyItemBlocking", at = @At("HEAD"))
    private void combat_tweaks$beforeBlocking(ServerLevel level, DamageSource source, float damage,
                                              CallbackInfoReturnable<Optional<Float>> cir) {
        this.combat_tweaks$parryActiveTicks =
                (Object) this instanceof ServerPlayer ? ParryManager.activeBlockTicks((LivingEntity) (Object) this) : -1;
    }

    @Inject(method = "applyItemBlocking", at = @At("RETURN"))
    private void combat_tweaks$afterBlocking(ServerLevel level, DamageSource source, float damage,
                                             CallbackInfoReturnable<Optional<Float>> cir) {
        int activeTicks = this.combat_tweaks$parryActiveTicks;
        this.combat_tweaks$parryActiveTicks = -1;
        if (activeTicks >= 0 && cir.getReturnValue().isPresent() && (Object) this instanceof ServerPlayer player) {
            ParryManager.onBlocked(player, level, source, activeTicks);
        }
    }
}

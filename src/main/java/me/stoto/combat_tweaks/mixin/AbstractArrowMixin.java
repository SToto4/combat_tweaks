package me.stoto.combat_tweaks.mixin;

import me.stoto.combat_tweaks.headshot.HeadshotManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fejlövés: az AbstractArrow.onHitEntity-ben a sebzés egyetlen helyen, az Entity.hurtOrSimulate hívásban adódik ki.
 * Két szűk hook: a metódus elején eltesszük a találat helyét és célpontját, majd a sebzés argumentumot módosítjuk.
 * A @ModifyArg összefűződik más modok ugyanilyen hookjaival, nem írja felül az eredeti hívást.
 */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowMixin {

    @Unique
    private Vec3 combat_tweaks$hitPos;
    @Unique
    private Entity combat_tweaks$hitEntity;

    @Inject(method = "onHitEntity", at = @At("HEAD"))
    private void combat_tweaks$captureHit(EntityHitResult hitResult, CallbackInfo ci) {
        this.combat_tweaks$hitPos = hitResult.getLocation();
        this.combat_tweaks$hitEntity = hitResult.getEntity();
    }

    @ModifyArg(method = "onHitEntity",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;hurtOrSimulate(Lnet/minecraft/world/damagesource/DamageSource;F)Z"),
            index = 1)
    private float combat_tweaks$headshotDamage(float damage) {
        return HeadshotManager.apply((AbstractArrow) (Object) this, this.combat_tweaks$hitEntity,
                this.combat_tweaks$hitPos, damage);
    }
}

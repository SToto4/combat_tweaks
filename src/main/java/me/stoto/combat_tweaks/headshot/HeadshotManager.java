package me.stoto.combat_tweaks.headshot;

import me.stoto.combat_tweaks.config.CombatTweaksConfig;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.Vec3;

/**
 * Fejlövés: ha a nyílvessző a célpont hitboxának felső sávjában találja el az élőlényt, a sebzés megnő.
 * Az AbstractArrowMixin hívja az onHitEntity-n belül, közvetlenül a sebzés kiadása előtt.
 */
public final class HeadshotManager {

    private static final float DING_VOLUME = 0.8f;
    private static final float DING_PITCH = 1.4f;

    private HeadshotManager() {
    }

    /**
     * @param arrow  a találó nyílvessző
     * @param entity a találat célpontja
     * @param hitPos a becsapódás pontos helye (az EntityHitResult-ból)
     * @param damage a vanília által kiszámolt sebzés
     * @return a (fejlövésnél megnövelt) sebzés
     */
    public static float apply(AbstractArrow arrow, Entity entity, Vec3 hitPos, float damage) {
        CombatTweaksConfig config = CombatTweaksConfig.get();
        if (!config.headshotEnabled
                || hitPos == null
                || !(arrow.level() instanceof ServerLevel level)
                || !(entity instanceof LivingEntity target)) {
            return damage;
        }

        double height = target.getBbHeight();
        if (height <= 0.0) {
            return damage;
        }
        double hitRatio = (hitPos.y - target.getY()) / height;
        if (hitRatio < config.headshotHeightRatio) {
            return damage;
        }

        level.sendParticles(ParticleTypes.CRIT, hitPos.x, hitPos.y, hitPos.z, 6, 0.15, 0.15, 0.15, 0.2);
        if (arrow.getOwner() instanceof ServerPlayer shooter && shooter != target) {
            // A hang a lövő helyén szól, a közelben lévők is hallják
            level.playSound(null, shooter.getX(), shooter.getEyeY(), shooter.getZ(),
                    SoundEvents.ARROW_HIT_PLAYER, SoundSource.PLAYERS, DING_VOLUME, DING_PITCH);
        }
        return (float) (damage * config.headshotMultiplier);
    }
}

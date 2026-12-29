package me.stoto.combat_tweaks.dodge;

import me.stoto.combat_tweaks.config.CombatTweaksConfig;
import me.stoto.combat_tweaks.data.CombatAttachments;
import me.stoto.combat_tweaks.data.StaminaData;
import me.stoto.combat_tweaks.network.DodgeRequestPayload;
import me.stoto.combat_tweaks.stamina.StaminaManager;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Szerveroldali kitérés: a kliens kérésére rövid, vízszintes lökést ad a játékosnak, állóképességet von le,
 * és rövid időre elhárítja a beérkező sebzést (a void / /kill jellegű sebzés kivételével).
 */
public final class DodgeManager {

    private DodgeManager() {
    }

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(DodgeRequestPayload.TYPE,
                (payload, context) -> tryDodge(context.player(), payload.forward(), payload.strafe()));
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(DodgeManager::allowDamage);
    }

    /** Minden sebzésnél lefut, ezért a nem játékosokat azonnal kiszűri, és nem hoz létre attachmentet. */
    private static boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
        if (!(entity instanceof ServerPlayer player)) {
            return true;
        }
        StaminaData data = player.getAttached(CombatAttachments.STAMINA);
        if (data == null || player.level().getGameTime() >= data.dodgeInvulnerableUntilTick) {
            return true;
        }
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    private static void tryDodge(ServerPlayer player, int forwardInput, int strafeInput) {
        CombatTweaksConfig config = CombatTweaksConfig.get();
        if (!config.dodgeEnabled) {
            return;
        }
        if (!player.isAlive() || player.isSpectator() || player.isPassenger()
                || player.isSleeping() || player.isFallFlying()) {
            return;
        }
        if (!config.dodgeAllowMidair && !player.onGround()) {
            return;
        }

        ServerLevel level = player.level();
        long now = level.getGameTime();
        StaminaData data = CombatAttachments.stamina(player);
        if (now - data.lastDodgeTick < config.dodgeCooldownTicks) {
            return;
        }

        // Kreatív módban, kikapcsolt staminánál és Regeneráció alatt a kitérés ingyenes
        float cost = (float) config.dodgeCost;
        if (!StaminaManager.canAfford(player, cost)) {
            return;
        }
        StaminaManager.drain(player, cost);

        data.lastDodgeTick = now;
        data.dodgeInvulnerableUntilTick = now + config.dodgeIFramesTicks;

        applyImpulse(player, config, Integer.signum(forwardInput), Integer.signum(strafeInput));
        playFeedback(level, player);
    }

    /**
     * A lökés iránya a játékos nézési irányához (csak a vízszintes forgás) képest számolt: előre / hátra és
     * jobbra / balra. Ha nincs iránygomb lenyomva, hátra lép. Földön kis felfelé ívet is ad.
     */
    private static void applyImpulse(ServerPlayer player, CombatTweaksConfig config, int forward, int strafe) {
        if (forward == 0 && strafe == 0) {
            forward = -1;
        }

        double yaw = Math.toRadians(player.getYRot());
        double lookX = -Math.sin(yaw);
        double lookZ = Math.cos(yaw);
        double rightX = -Math.cos(yaw);
        double rightZ = -Math.sin(yaw);

        double dx = forward * lookX + strafe * rightX;
        double dz = forward * lookZ + strafe * rightZ;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1.0E-4) {
            return;
        }
        dx = dx / length * config.dodgeSpeed;
        dz = dz / length * config.dodgeSpeed;

        double dy = player.onGround() ? config.dodgeUpwardBoost : player.getDeltaMovement().y;
        player.setDeltaMovement(new Vec3(dx, dy, dz));
        // A saját mozgás csak a syncVelocity jelzésre megy át a kliensnek (a needsSync csak a többi játékosnak)
        player.syncVelocity = true;
    }

    private static void playFeedback(ServerLevel level, ServerPlayer player) {
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        level.sendParticles(ParticleTypes.CLOUD, x, y + 0.1, z, 4, 0.25, 0.05, 0.25, 0.02);
        level.sendParticles(ParticleTypes.POOF, x, y + 0.1, z, 2, 0.2, 0.05, 0.2, 0.01);
        level.playSound(null, x, y, z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.35f, 1.6f);
    }
}

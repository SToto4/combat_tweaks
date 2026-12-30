package me.stoto.combat_tweaks.parry;

import me.stoto.combat_tweaks.CombatTweaksMod;
import me.stoto.combat_tweaks.config.CombatTweaksConfig;
import me.stoto.combat_tweaks.data.CombatAttachments;
import me.stoto.combat_tweaks.data.StaminaData;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.phys.Vec3;

/**
 * Tökéletes hárítás: ha a pajzs a tényleges aktiválása után rövid időn belül hárít egy közelharci ütést vagy
 * nyílvesszőt, a támadó (közelharcnál) visszalökődik és legyengül, a játékos pedig gyorsabb állóképesség-visszatöltést
 * és egy riposte bónuszt kap. A hárítást a LivingEntityMixin jelzi, ez az osztály csak a döntést és a hatásokat tartalmazza.
 */
public final class ParryManager {

    private static final Identifier RIPOSTE_MODIFIER =
            Identifier.fromNamespaceAndPath(CombatTweaksMod.MOD_ID, "parry_riposte_damage");

    private static final double STAGGER_KNOCKBACK = 0.8;
    private static final double STAGGER_LIFT = 0.2;
    /** A Lassúság szintje (0 = I, 1 = II) és a Gyengeségé. */
    private static final int SLOWNESS_AMPLIFIER = 1;
    private static final int WEAKNESS_AMPLIFIER = 0;

    private ParryManager() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(ParryManager::onServerTick);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(ParryManager::consumeRiposteOnHit);
    }

    /**
     * A pajzs aktiválása óta eltelt tickek száma (0 = az első tick, amikor már blokkol), vagy -1, ha a játékos nem
     * használ blokkoló tárgyat, vagy a pajzs még nem aktív. A vanília pajzs a felemelés után blockDelayTicks idővel
     * kezd blokkolni, a hárítási ablak ettől a ponttól számít. Az állapotot nem tároljuk, a használati időből adódik.
     */
    public static int activeBlockTicks(LivingEntity entity) {
        if (!entity.isUsingItem()) {
            return -1;
        }
        BlocksAttacks blocksAttacks = entity.getUseItem().get(DataComponents.BLOCKS_ATTACKS);
        if (blocksAttacks == null) {
            return -1;
        }
        int active = entity.getTicksUsingItem() - blocksAttacks.blockDelayTicks();
        return active >= 0 ? active : -1;
    }

    /**
     * Akkor hívja a LivingEntityMixin, ha a pajzs ténylegesen hárított egy találatot.
     *
     * @param activeTicks a pajzs aktiválása óta eltelt tickek a találat pillanatában
     */
    public static void onBlocked(ServerPlayer player, ServerLevel level, DamageSource source, int activeTicks) {
        CombatTweaksConfig config = CombatTweaksConfig.get();
        if (!config.parryEnabled || activeTicks < 0 || activeTicks >= config.parryWindowTicks) {
            return;
        }

        Entity direct = source.getDirectEntity();
        boolean melee = direct instanceof LivingEntity && !source.is(DamageTypeTags.IS_PROJECTILE);
        boolean arrow = direct instanceof AbstractArrow;
        if (!melee && !arrow) {
            return;
        }

        StaminaData data = CombatAttachments.stamina(player);
        data.parryBuffUntilTick = level.getGameTime() + config.parryBuffDurationTicks;
        data.parryRiposteReady = true;

        if (melee) {
            staggerAttacker(player, (LivingEntity) direct, config);
        }
        playFeedback(level, player);
    }

    private static void staggerAttacker(ServerPlayer defender, LivingEntity attacker, CombatTweaksConfig config) {
        double dx = attacker.getX() - defender.getX();
        double dz = attacker.getZ() - defender.getZ();
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length > 1.0E-4) {
            double resistance = Math.max(0.0, 1.0 - attacker.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            double strength = STAGGER_KNOCKBACK * resistance;
            attacker.push(dx / length * strength, STAGGER_LIFT * resistance, dz / length * strength);
            // Játékos támadónak a saját mozgását is el kell küldeni
            attacker.syncVelocity = true;
        }
        if (config.parryStaggerTicks > 0) {
            // ambient = false, visible (részecskék) = false, showIcon = true
            attacker.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, config.parryStaggerTicks, SLOWNESS_AMPLIFIER,
                    false, false, true));
            attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, config.parryStaggerTicks, WEAKNESS_AMPLIFIER,
                    false, false, true));
        }
    }

    private static void playFeedback(ServerLevel level, ServerPlayer player) {
        // A pajzs kb. a játékos előtt, mellmagasságban van
        Vec3 pos = player.getEyePosition().add(player.getViewVector(1.0F).scale(0.7)).add(0.0, -0.3, 0.0);
        level.sendParticles(ParticleTypes.CRIT, pos.x, pos.y, pos.z, 6, 0.15, 0.15, 0.15, 0.3);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 4, 0.15, 0.15, 0.15, 0.1);
        level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.6f, 1.8f);
    }

    /**
     * A játékos első közelharci találata elhasználja a riposte bónuszt. A sebzés összege ekkorra már ki van számolva
     * (az attribútum olvasása a hurt hívás előtt történik), ezért a módosító azonnali levétele nem érinti ezt a találatot.
     */
    private static boolean consumeRiposteOnHit(LivingEntity target, DamageSource source, float amount) {
        if (source.getEntity() instanceof ServerPlayer attacker && source.getDirectEntity() == attacker && attacker != target) {
            StaminaData data = attacker.getAttached(CombatAttachments.STAMINA);
            if (data != null && data.parryRiposteReady) {
                data.parryRiposteReady = false;
                AttributeInstance attackDamage = attacker.getAttribute(Attributes.ATTACK_DAMAGE);
                if (attackDamage != null) {
                    attackDamage.removeModifier(RIPOSTE_MODIFIER);
                }
            }
        }
        return true;
    }

    private static void onServerTick(MinecraftServer server) {
        CombatTweaksConfig config = CombatTweaksConfig.get();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            StaminaData data = player.getAttached(CombatAttachments.STAMINA);
            if (data == null) {
                continue;
            }
            updateRiposteModifier(player, data, config);
        }
    }

    /**
     * A riposte bónusz átmeneti ATTACK_DAMAGE szorzóként él, amíg a jutalom tart és a bónusz nincs elhasználva.
     * Mixin nélkül, az attribútum-rendszeren át működik. Az attribútum csak változáskor íródik.
     */
    private static void updateRiposteModifier(ServerPlayer player, StaminaData data, CombatTweaksConfig config) {
        AttributeInstance attackDamage = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attackDamage == null) {
            return;
        }
        boolean buffActive = config.parryEnabled && player.level().getGameTime() < data.parryBuffUntilTick;
        if (!buffActive) {
            // A lejárt, el nem használt bónusz is elfogy
            data.parryRiposteReady = false;
        }
        boolean active = buffActive && data.parryRiposteReady;
        AttributeModifier current = attackDamage.getModifier(RIPOSTE_MODIFIER);

        if (active) {
            double amount = config.parryRiposteMultiplier - 1.0;
            if (current == null || current.amount() != amount) {
                attackDamage.addOrUpdateTransientModifier(new AttributeModifier(
                        RIPOSTE_MODIFIER, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        } else if (current != null) {
            attackDamage.removeModifier(RIPOSTE_MODIFIER);
        }
    }
}

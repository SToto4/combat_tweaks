package me.stoto.combat_tweaks.stamina;

import me.stoto.combat_tweaks.config.CombatTweaksConfig;
import me.stoto.combat_tweaks.data.CombatAttachments;
import me.stoto.combat_tweaks.data.StaminaData;
import me.stoto.combat_tweaks.network.CombatNetworking;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import me.stoto.combat_tweaks.CombatTweaksMod;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.Scoreboard;

/**
 * Szerveroldali állóképesség: levonás futásra, ütésre, íj / számszeríj húzására és blokktörésre,
 * késleltetett visszatöltődés. Regeneráció bájital alatt semmi sem vonódik le.
 */
public final class StaminaManager {

    private static final int TICKS_PER_SECOND = 20;
    /** Ennél kisebb ütés-töltöttségnél is ennyi arányt vonunk le, hogy a spammelés se legyen ingyenes. */
    private static final float MIN_ATTACK_CHARGE = 0.25f;
    /** Vízszintes sebességnégyzet (blokk/tick)^2: a gyaloglás (~0,046) és a sprint (~0,078) közötti küszöb. */
    private static final double SPRINT_LIKE_SPEED_SQR = 0.06;
    /** Az üres állóképesség miatti sebzés-csökkentő átmeneti attribútum-módosító azonosítója. */
    private static final Identifier EMPTY_STAMINA_MODIFIER =
            Identifier.fromNamespaceAndPath(CombatTweaksMod.MOD_ID, "empty_stamina_damage");

    private StaminaManager() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(StaminaManager::onServerTick);

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (player instanceof ServerPlayer serverPlayer && entity instanceof LivingEntity) {
                float charge = Math.max(MIN_ATTACK_CHARGE, serverPlayer.getAttackStrengthScale(0.5f));
                drain(serverPlayer, (float) (CombatTweaksConfig.get().attackCost * charge));
            }
            return InteractionResult.PASS;
        });

        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            // A pillanatok alatt kitörhető blokkokért (fű, virág) nem jár levonás
            if (player instanceof ServerPlayer serverPlayer && state.getDestroySpeed(level, pos) > 0f) {
                drain(serverPlayer, (float) CombatTweaksConfig.get().blockBreakCost);
            }
        });

        ServerPlayerEvents.JOIN.register(CombatNetworking::onJoin);
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> CombatNetworking.forceSync(newPlayer));
    }

    /**
     * Levonja az állóképességet, és újraindítja a visszatöltési késleltetést. Nem von le semmit, ha a funkció
     * ki van kapcsolva, a játékos kreatív / megfigyelő, vagy Regeneráció hatás alatt áll.
     */
    public static void drain(ServerPlayer player, float amount) {
        if (amount <= 0f || !isAffected(player)) {
            return;
        }
        float adjusted = amount * getStaminaCostMultiplier(player);
        StaminaData data = CombatAttachments.stamina(player);
        data.stamina = Math.max(0f, data.stamina - adjusted);
        data.lastUseTick = player.level().getGameTime();
    }

    private static float getStaminaCostMultiplier(ServerPlayer player) {
        Scoreboard scoreboard = player.level().getScoreboard();
        Objective objective = scoreboard.getObjective("rpg_skills_stamina_pct");
        if (objective == null) {
            return 1f;
        }
        ReadOnlyScoreInfo score = scoreboard.getPlayerScoreInfo(player, objective);
        if (score == null) {
            return 1f;
        }
        int pct = Math.max(10, Math.min(200, score.value()));
        return pct / 100f;
    }

    /**
     * Igaz, ha a játékosnak van legalább ennyi állóképessége, vagy a levonás rá nem vonatkozik (kikapcsolt
     * funkció, kreatív / megfigyelő mód, Regeneráció hatás).
     */
    public static boolean canAfford(ServerPlayer player, float amount) {
        return !isAffected(player) || CombatAttachments.stamina(player).stamina >= amount;
    }

    private static boolean isAffected(ServerPlayer player) {
        return CombatTweaksConfig.get().staminaEnabled
                && !player.isCreative()
                && !player.isSpectator()
                && !player.hasEffect(MobEffects.REGENERATION);
    }

    private static void onServerTick(MinecraftServer server) {
        CombatTweaksConfig config = CombatTweaksConfig.get();
        if (!config.staminaEnabled) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            tickPlayer(player, config);
        }
    }

    private static void tickPlayer(ServerPlayer player, CombatTweaksConfig config) {
        StaminaData data = CombatAttachments.stamina(player);
        int max = config.maxStamina;

        // A vanília a szerveren az ugrásnál növeli az ugrás-statisztikát, ennek változásából ismerjük fel az ugrást
        // (mixin nélkül). Az első olvasás csak alapértéket vesz fel, hogy belépéskor ne számoljon ugrást.
        int jumps = player.getStats().getValue(Stats.CUSTOM, Stats.JUMP);
        boolean jumped = data.lastJumpCount != Integer.MIN_VALUE && jumps > data.lastJumpCount;
        data.lastJumpCount = jumps;

        if (player.isCreative() || player.isSpectator()) {
            data.stamina = max;
        } else {
            if (jumped) {
                drain(player, (float) config.jumpCost);
            }
            if (player.isSprinting()) {
                drain(player, (float) (config.sprintCostPerSecond / TICKS_PER_SECOND));
            }
            if (player.isUsingItem() && isRangedWeapon(player.getUseItem())) {
                drain(player, (float) (config.bowDrawCostPerSecond / TICKS_PER_SECOND));
            }

            long now = player.level().getGameTime();
            // A vanília Player.attack() a szerveren leállítja a sprintet, miközben a játékos tovább fut, ezért a
            // futási sebességet is sprintelésnek tekintjük
            boolean sprintLike = player.isSprinting()
                    || player.getDeltaMovement().horizontalDistanceSqr() > SPRINT_LIKE_SPEED_SQR;
            if (sprintLike) {
                // Sprintelés közben soha nem indulhat el a visszatöltődés, a késleltetés a sprint végétől számít
                data.lastUseTick = now;
            }
            if (!sprintLike && now - data.lastUseTick >= config.staminaRegenDelayTicks) {
                double regen = config.staminaRegenPerSecond;
                if (config.parryEnabled && now < data.parryBuffUntilTick) {
                    regen *= config.parryStaminaRegenMultiplier;
                }
                data.stamina += (float) (regen / TICKS_PER_SECOND);
            }
            // A maximum a konfigban menet közben is csökkenhet
            data.stamina = Math.min(data.stamina, max);
        }

        updateEmptyStaminaPenalty(player, data, config);
        CombatNetworking.syncStamina(player, data, max, false);
    }

    /**
     * 0 állóképességnél átmeneti ATTACK_DAMAGE szorzót ad a játékosnak, amint újra van állóképessége, leveszi.
     * Mixin nélkül, az attribútum-rendszeren át működik, ezért csak a közelharci sebzést érinti (az íj lövedéke
     * nem). Az attribútum csak változáskor íródik, tickenként egy azonosító szerinti keresés.
     */
    private static void updateEmptyStaminaPenalty(ServerPlayer player, StaminaData data, CombatTweaksConfig config) {
        AttributeInstance attackDamage = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attackDamage == null) {
            return;
        }
        boolean active = config.emptyStaminaPenaltyEnabled
                && config.emptyStaminaDamageMultiplier < 1.0
                && !player.isCreative()
                && !player.isSpectator()
                && data.stamina <= 0f;
        AttributeModifier current = attackDamage.getModifier(EMPTY_STAMINA_MODIFIER);

        if (active) {
            double amount = config.emptyStaminaDamageMultiplier - 1.0;
            if (current == null || current.amount() != amount) {
                attackDamage.addOrUpdateTransientModifier(new AttributeModifier(
                        EMPTY_STAMINA_MODIFIER, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        } else if (current != null) {
            attackDamage.removeModifier(EMPTY_STAMINA_MODIFIER);
        }
    }

    private static boolean isRangedWeapon(ItemStack stack) {
        return stack.is(Items.BOW) || stack.is(Items.CROSSBOW);
    }
}

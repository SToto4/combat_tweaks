package me.stoto.combat_tweaks.client.input;

import me.stoto.combat_tweaks.client.ClientServerFeatures;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Átsuhintás a magas füvön: ha a bal kattintás olyan blokkra megy, aminek nincs ütköződoboza (fű, páfrány, virág),
 * és a célkereszt vonalán, támadási hatótávon belül van egy élő entitás, a blokk kiütése helyett az entitást
 * támadjuk meg. A támadás a vanília {@code gameMode.attack(...)} útján megy, így a szerver a megszokott támadási
 * csomagot kapja (a szerveroldali események, pl. a stamina levonás ugyanúgy lefutnak, mint közvetlen ütésnél).
 */
public final class SwingThroughGrass {

    /**
     * A callback utolsó hívásának ideje (a kliens játékos tickCount értéke). Nyomva tartott bal gombnál a vanília
     * minden tickben újra a blokktörést hívja, így a hívások 1 tickenként követik egymást. Új kattintásnak az számít,
     * ha az előző hívás óta legalább 2 tick telt el.
     */
    private static int lastCallTick = Integer.MIN_VALUE / 2;

    private SwingThroughGrass() {
    }

    public static void register() {
        AttackBlockCallback.EVENT.register(SwingThroughGrass::onAttackBlock);
    }

    private static InteractionResult onAttackBlock(Player player, Level level, InteractionHand hand, BlockPos pos,
                                                   Direction direction) {
        // Az esemény az integrált szerveren is lefut, de a döntés kizárólag a kliens oldalon történik
        if (!level.isClientSide() || !ClientServerFeatures.swingThroughGrass()) {
            return InteractionResult.PASS;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gameMode == null || minecraft.player != player) {
            return InteractionResult.PASS;
        }

        BlockState state = level.getBlockState(pos);
        if (!state.getCollisionShape(level, pos).isEmpty()) {
            return InteractionResult.PASS;
        }
        EntityHitResult target = findTarget(player, level);
        if (target == null) {
            return InteractionResult.PASS;
        }

        // Mob van a növény mögött: a blokktörést mindig lenyeljük, de támadni csak friss kattintásnál támadunk
        boolean freshClick = player.tickCount - lastCallTick > 1;
        lastCallTick = player.tickCount;
        if (freshClick) {
            minecraft.gameMode.attack(player, target.getEntity());
        }
        return InteractionResult.SUCCESS;
    }

    /** A célkereszt vonalán lévő legközelebbi élő entitás hatótávon belül, ha nincs köztük tömör blokk. */
    private static EntityHitResult findTarget(Player player, Level level) {
        double reach = player.entityInteractionRange();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(reach));
        AABB searchBox = player.getBoundingBox().expandTowards(look.scale(reach)).inflate(1.0);

        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, searchBox,
                entity -> entity instanceof LivingEntity && entity.isAlive() && !entity.isSpectator() && entity.isPickable(),
                reach * reach);
        if (hit == null) {
            return null;
        }

        // A fegyver saját hatótávját a vanília is ellenőrzi
        AttackRange customRange = player.getMainHandItem().get(DataComponents.ATTACK_RANGE);
        if (customRange != null && !customRange.isInRange(player, hit.getLocation())) {
            return null;
        }

        // Csak az ütköződoboz nélküli blokkok (fű, virág) lehetnek útban, tömör blokkon át nem támadunk
        HitResult obstruction = level.clip(
                new ClipContext(eye, hit.getLocation(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return obstruction.getType() == HitResult.Type.MISS ? hit : null;
    }
}

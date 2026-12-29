package me.stoto.combat_tweaks.data;

import me.stoto.combat_tweaks.CombatTweaksMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

public final class CombatAttachments {

    /**
     * Nem perzisztens, szerveroldali játékosállapot (nincs persistent és copyOnDeath, így halál után alaphelyzet).
     * A SynchedEntityData helyett Data Attachment, a kliensre a saját payload szinkronizál (csak változáskor).
     */
    public static final AttachmentType<StaminaData> STAMINA = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath(CombatTweaksMod.MOD_ID, "stamina"),
            builder -> builder.initializer(StaminaData::new));

    private CombatAttachments() {
    }

    /** Osztálybetöltést kényszerít, hogy a regisztráció az inicializáláskor megtörténjen. */
    public static void init() {
    }

    public static StaminaData stamina(Player player) {
        return player.getAttachedOrCreate(STAMINA);
    }
}

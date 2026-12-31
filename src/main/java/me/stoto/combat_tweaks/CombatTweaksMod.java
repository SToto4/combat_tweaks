package me.stoto.combat_tweaks;

import me.stoto.combat_tweaks.config.CombatTweaksConfig;
import me.stoto.combat_tweaks.data.CombatAttachments;
import me.stoto.combat_tweaks.dodge.DodgeManager;
import me.stoto.combat_tweaks.network.CombatNetworking;
import me.stoto.combat_tweaks.parry.ParryManager;
import me.stoto.combat_tweaks.prone.ProneManager;
import me.stoto.combat_tweaks.stamina.StaminaManager;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CombatTweaksMod implements ModInitializer {

    public static final String MOD_ID = "combat_tweaks";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        CombatTweaksConfig.load();
        CombatAttachments.init();
        CombatNetworking.registerPayloads();
        StaminaManager.register();
        DodgeManager.register();
        ParryManager.register();
        ProneManager.register();

        LOGGER.info("Combat Tweaks initialized");
    }
}

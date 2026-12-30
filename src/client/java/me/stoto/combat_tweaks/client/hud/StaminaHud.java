package me.stoto.combat_tweaks.client.hud;

import me.stoto.combat_tweaks.CombatTweaksMod;
import me.stoto.combat_tweaks.client.ClientStaminaState;
import me.stoto.combat_tweaks.client.config.CombatTweaksClientConfig;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;

/**
 * Vékony állóképesség-csík a képernyő közepén. Az alapértelmezett hely a vanília sorok (páncél, étel, buborék)
 * és a biome_climate szomjúság-ikonjainak sora fölött van, így semmivel nem ütközik. Az alapértelmezett helyhez
 * képest a staminaHudOffsetX / staminaHudOffsetY állítja.
 */
public final class StaminaHud {

    private static final int BAR_WIDTH = 60;
    private static final int BAR_HEIGHT = 4;
    /** A csík teteje ennyivel van a képernyő alja fölött (a buborék-sor teteje a képernyő alja fölött 59 képpont). */
    private static final int BOTTOM_MARGIN = 66;

    private static final int COLOR_NORMAL = 0x6FCF6F;
    private static final int COLOR_LOW = 0xE05A4F;
    /** A tökéletes hárítás jutalmának ideje alatti arany szín. */
    private static final int COLOR_PARRY = 0xFFC83D;
    private static final int LOW_THRESHOLD_PERCENT = 30;

    private StaminaHud() {
    }

    public static void register() {
        HudElement element = StaminaHud::extract;
        HudElementRegistry.attachElementAfter(VanillaHudElements.FOOD_BAR,
                Identifier.fromNamespaceAndPath(CombatTweaksMod.MOD_ID, "stamina_hud"), element);
    }

    private static void extract(GuiGraphicsExtractor graphics) {
        CombatTweaksClientConfig config = CombatTweaksClientConfig.get();
        if (!config.staminaHudEnabled || !ClientStaminaState.received()) {
            return;
        }
        boolean parryActive = ClientStaminaState.parryActive();
        // Teli staminánál is látszik, amíg a hárítás jutalma (arany csík) tart
        if (config.hideStaminaWhenFull && ClientStaminaState.isFull() && !parryActive) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isCreative() || player.isSpectator()) {
            return;
        }

        float fraction = ClientStaminaState.fraction();
        int x = graphics.guiWidth() / 2 - BAR_WIDTH / 2 + config.staminaHudOffsetX;
        int y = graphics.guiHeight() - BOTTOM_MARGIN + config.staminaHudOffsetY;
        int filled = Math.round(BAR_WIDTH * fraction);

        graphics.fill(x - 1, y - 1, x + BAR_WIDTH + 1, y + BAR_HEIGHT + 1, withAlpha(0x000000, 110));
        int color = parryActive ? COLOR_PARRY : barColor(fraction);
        graphics.fill(x, y, x + filled, y + BAR_HEIGHT, withAlpha(color, 230));
    }

    /** Alacsony állóképességnél pirosba vált, egyébként zöld. */
    private static int barColor(float fraction) {
        float low = LOW_THRESHOLD_PERCENT / 100f;
        if (fraction >= low) {
            return COLOR_NORMAL;
        }
        return blend(COLOR_LOW, COLOR_NORMAL, fraction / low);
    }

    private static int blend(int from, int to, float t) {
        int r = Math.round(((from >> 16) & 0xFF) * (1 - t) + ((to >> 16) & 0xFF) * t);
        int g = Math.round(((from >> 8) & 0xFF) * (1 - t) + ((to >> 8) & 0xFF) * t);
        int b = Math.round((from & 0xFF) * (1 - t) + (to & 0xFF) * t);
        return (r << 16) | (g << 8) | b;
    }

    /** ARGB szín összeállítása: alpha 0..255, rgb az alsó 24 biten. */
    private static int withAlpha(int rgb, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (rgb & 0xFFFFFF);
    }
}

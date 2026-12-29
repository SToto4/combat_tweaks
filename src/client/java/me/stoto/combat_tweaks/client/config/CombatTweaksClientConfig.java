package me.stoto.combat_tweaks.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import me.stoto.combat_tweaks.CombatTweaksMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** A HUD kliensoldali beállításai (config/combat_tweaks_client.json). Nincs hatása a szerverre. */
public final class CombatTweaksClientConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "combat_tweaks_client.json";

    private static CombatTweaksClientConfig instance = new CombatTweaksClientConfig();

    /** Az állóképesség-csík megjelenítése. */
    public boolean staminaHudEnabled = true;
    /** A csík vízszintes eltolása képpontban a képernyő közepéhez képest (-2000..2000). */
    public int staminaHudOffsetX = 0;
    /** A csík függőleges eltolása képpontban az alapértelmezett helyhez képest (-2000..2000, a pozitív lefelé). */
    public int staminaHudOffsetY = 0;
    /** Teli állóképességnél elrejti a csíkot. */
    public boolean hideStaminaWhenFull = true;

    public static CombatTweaksClientConfig get() {
        return instance;
    }

    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
        CombatTweaksClientConfig loaded = null;

        if (Files.isRegularFile(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                loaded = GSON.fromJson(reader, CombatTweaksClientConfig.class);
            } catch (IOException | RuntimeException e) {
                CombatTweaksMod.LOGGER.error("Nem sikerült beolvasni a {} fájlt, alapértékek lesznek használva", path, e);
            }
        }

        if (loaded == null) {
            loaded = new CombatTweaksClientConfig();
        }
        loaded.sanitize();
        instance = loaded;
        save(path);
    }

    private static void save(Path path) {
        Path temp = path.resolveSibling(path.getFileName() + ".tmp");
        try {
            try (Writer writer = Files.newBufferedWriter(temp)) {
                GSON.toJson(instance, writer);
            }
            try {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            CombatTweaksMod.LOGGER.error("Nem sikerült menteni a {} fájlt", path, e);
        }
    }

    private void sanitize() {
        staminaHudOffsetX = Math.max(-2000, Math.min(2000, staminaHudOffsetX));
        staminaHudOffsetY = Math.max(-2000, Math.min(2000, staminaHudOffsetY));
    }
}

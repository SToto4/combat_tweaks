package me.stoto.combat_tweaks.config;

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

/**
 * A mod szerveroldali JSON konfigurációja (config/combat_tweaks.json). A hiányzó mezők a Java oldali
 * alapértéket kapják, a fájl betöltés után érvényesítve (sanitize) atomi módon visszaíródik.
 */
public final class CombatTweaksConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "combat_tweaks.json";

    private static CombatTweaksConfig instance = new CombatTweaksConfig();

    // --- Állóképesség (stamina) ---
    /** Az állóképesség funkció ki-be kapcsolója. Kikapcsolva nincs levonás, a HUD-csík sem jelenik meg. */
    public boolean staminaEnabled = true;
    /** Az állóképesség felső határa (10..1000). */
    public int maxStamina = 100;
    /** Visszatöltődés másodpercenként (0..1000), a késleltetés letelte után. */
    public double staminaRegenPerSecond = 15.0;
    /** Ennyi tickig nem tölt vissza az utolsó felhasználás után (0..200; 12 tick = 0,6 mp). */
    public int staminaRegenDelayTicks = 12;
    /** Futás költsége másodpercenként (0..1000). */
    public double sprintCostPerSecond = 4.0;
    /** Egy teljesen feltöltött közelharci ütés költsége (0..1000). Részleges töltöttségnél arányosan kevesebb. */
    public double attackCost = 6.0;
    /** Íj és számszeríj felhúzásának / felhúzva tartásának költsége másodpercenként (0..1000). */
    public double bowDrawCostPerSecond = 8.0;
    /** Egy kitört blokk költsége (0..1000). A pillanatok alatt kitörhető növényekért nem jár. */
    public double blockBreakCost = 1.0;

    public static CombatTweaksConfig get() {
        return instance;
    }

    /** Betölti a konfigot; hiba esetén az alapértékeket használja. A fájlt érvényesítés után visszaírja. */
    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
        CombatTweaksConfig loaded = null;

        if (Files.isRegularFile(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                loaded = GSON.fromJson(reader, CombatTweaksConfig.class);
            } catch (IOException | RuntimeException e) {
                CombatTweaksMod.LOGGER.error("Nem sikerült beolvasni a {} fájlt, alapértékek lesznek használva", path, e);
            }
        }

        if (loaded == null) {
            loaded = new CombatTweaksConfig();
        }
        loaded.sanitize();
        instance = loaded;
        save(path);
    }

    /** Ideiglenes fájlba ír, majd atomi átnevezéssel cseréli a célfájlt, így megszakadt írás sem rongálja a konfigot. */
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

    /** A hibás (pl. negatív vagy NaN) értékeket értelmes tartományba szorítja. */
    private void sanitize() {
        maxStamina = clamp(maxStamina, 10, 1000);
        staminaRegenPerSecond = clamp(staminaRegenPerSecond, 0.0, 1000.0);
        staminaRegenDelayTicks = clamp(staminaRegenDelayTicks, 0, 200);
        sprintCostPerSecond = clamp(sprintCostPerSecond, 0.0, 1000.0);
        attackCost = clamp(attackCost, 0.0, 1000.0);
        bowDrawCostPerSecond = clamp(bowDrawCostPerSecond, 0.0, 1000.0);
        blockBreakCost = clamp(blockBreakCost, 0.0, 1000.0);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double clamp(double value, double min, double max) {
        if (Double.isNaN(value)) return min;
        return Math.max(min, Math.min(max, value));
    }
}

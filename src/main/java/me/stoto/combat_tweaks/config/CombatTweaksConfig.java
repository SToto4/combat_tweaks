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
    /** Egy ugrás költsége (0..1000). */
    public double jumpCost = 3.0;

    // --- Üres állóképesség büntetése ---
    /** Ha igaz, 0 állóképességnél a közelharci sebzés csökken. A futást és az íjat nem érinti. */
    public boolean emptyStaminaPenaltyEnabled = true;
    /** A közelharci sebzés szorzója 0 állóképességnél (0.1..1.0; 1.0 = nincs büntetés). */
    public double emptyStaminaDamageMultiplier = 0.65;

    // --- Kitérés (dodge) ---
    /** A kitérés ki-be kapcsolója. */
    public boolean dodgeEnabled = true;
    /** A kitérés állóképesség-költsége (0..1000). */
    public double dodgeCost = 25.0;
    /** Két kitérés közti várakozás tickben (0..1200; 24 tick = 1,2 mp). */
    public int dodgeCooldownTicks = 24;
    /** A vízszintes lökés sebessége (0.1..3.0). */
    public double dodgeSpeed = 0.9;
    /** Földről indulva ennyi felfelé lökést is kap a játékos, ettől lesz kis íve (0..1.0). */
    public double dodgeUpwardBoost = 0.2;
    /** A sebezhetetlenségi ablak hossza tickben (0..40; 5 tick = 0,25 mp). 0 = nincs. */
    public int dodgeIFramesTicks = 5;
    /** Ha igaz, levegőben (ugrás, esés közben) is lehet kitérni. */
    public boolean dodgeAllowMidair = true;

    // --- Fekvés / kúszás ---
    /** A fekvés / kúszás gyorsgomb ki-be kapcsolója. Kikapcsolva a szerver figyelmen kívül hagyja a kérést. */
    public boolean proneEnabled = true;

    // --- Átsuhintás a magas füvön ---
    /**
     * Ha igaz, a nem ütköző növényzetre (fű, páfrány, virág) irányuló bal kattintás a mögötte lévő élő entitást
     * támadja meg. A kliens a belépéskor kapja meg ezt az értéket, addig a funkció ki van kapcsolva.
     */
    public boolean swingThroughGrassEnabled = true;

    // --- Fejlövés íjjal és számszeríjjal ---
    /** A fejlövés bónusz ki-be kapcsolója. */
    public boolean headshotEnabled = true;
    /**
     * A találat magassága a célpont hitboxán belül (0 = láb, 1 = fej teteje), ettől felfelé számít fejlövésnek
     * (0.5..0.95; 0.72 = a felső ~28%).
     */
    public double headshotHeightRatio = 0.72;
    /** A fejlövés sebzésszorzója (1.0..4.0). */
    public double headshotMultiplier = 1.5;

    // --- Tökéletes hárítás (parry) ---
    /** A tökéletes hárítás ki-be kapcsolója. */
    public boolean parryEnabled = true;
    /**
     * Ennyi tickig számít tökéletesnek a hárítás, a pajzs tényleges aktiválásától számítva (1..30; 8 tick = 0,4 mp).
     * A vanília pajzs a felemelés után 5 tickkel kezd blokkolni, az ablak ettől a ponttól indul.
     */
    public int parryWindowTicks = 8;
    /** A jutalom (gyorsabb visszatöltés, riposte) időtartama tickben (1..1200; 60 tick = 3 mp). */
    public int parryBuffDurationTicks = 60;
    /** Az állóképesség-visszatöltés szorzója a jutalom ideje alatt (1.0..10.0). */
    public double parryStaminaRegenMultiplier = 2.0;
    /** A hárítás utáni első közelharci találat sebzésszorzója (1.0..4.0). */
    public double parryRiposteMultiplier = 1.4;
    /** A hárított közelharci támadó Lassúság és Gyengeség hatásának ideje tickben (0..600; 30 tick = 1,5 mp). 0 = nincs. */
    public int parryStaggerTicks = 30;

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
        jumpCost = clamp(jumpCost, 0.0, 1000.0);

        emptyStaminaDamageMultiplier = clamp(emptyStaminaDamageMultiplier, 0.1, 1.0);

        dodgeCost = clamp(dodgeCost, 0.0, 1000.0);
        dodgeCooldownTicks = clamp(dodgeCooldownTicks, 0, 1200);
        dodgeSpeed = clamp(dodgeSpeed, 0.1, 3.0);
        dodgeUpwardBoost = clamp(dodgeUpwardBoost, 0.0, 1.0);
        dodgeIFramesTicks = clamp(dodgeIFramesTicks, 0, 40);

        headshotHeightRatio = clamp(headshotHeightRatio, 0.5, 0.95);
        headshotMultiplier = clamp(headshotMultiplier, 1.0, 4.0);

        parryWindowTicks = clamp(parryWindowTicks, 1, 30);
        parryBuffDurationTicks = clamp(parryBuffDurationTicks, 1, 1200);
        parryStaminaRegenMultiplier = clamp(parryStaminaRegenMultiplier, 1.0, 10.0);
        parryRiposteMultiplier = clamp(parryRiposteMultiplier, 1.0, 4.0);
        parryStaggerTicks = clamp(parryStaggerTicks, 0, 600);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double clamp(double value, double min, double max) {
        if (Double.isNaN(value)) return min;
        return Math.max(min, Math.min(max, value));
    }
}

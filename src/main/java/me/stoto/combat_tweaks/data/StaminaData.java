package me.stoto.combat_tweaks.data;

import me.stoto.combat_tweaks.config.CombatTweaksConfig;

/**
 * A játékos állóképesség-állapota. Futásidejű adat, nem perzisztens: belépéskor és újraéledéskor teli.
 * A "synced" mezők az utolsó hálózati szinkron értékét tartják, hogy csak változáskor küldjünk adatot.
 */
public final class StaminaData {

    public float stamina;
    /** Az utolsó állóképesség-levonás játékideje (a visszatöltési késleltetéshez). */
    public long lastUseTick = Long.MIN_VALUE / 2;

    /** Az utolsó kitérés játékideje (a várakozási időhöz). */
    public long lastDodgeTick = Long.MIN_VALUE / 2;
    /** A kitérés utáni sebezhetetlenség vége: ennél korábbi játékidőnél a játékos sebezhetetlen. */
    public long dodgeInvulnerableUntilTick = Long.MIN_VALUE / 2;

    /** A tökéletes hárítás jutalmának vége: ennél korábbi játékidőnél gyorsabb a visszatöltés, és él a riposte. */
    public long parryBuffUntilTick = Long.MIN_VALUE / 2;
    /** Igaz, ha a hárítás utáni első közelharci találat még nem használta el a riposte bónuszt. */
    public boolean parryRiposteReady = false;

    /** A vanília ugrás-statisztikájának utolsó látott értéke (MIN_VALUE: még nem olvastuk). */
    public int lastJumpCount = Integer.MIN_VALUE;

    /** A MIN_VALUE jelzi, hogy még nem volt szinkron. */
    public int syncedStamina = Integer.MIN_VALUE;
    public int syncedMax = Integer.MIN_VALUE;
    /** Az utoljára szinkronizált hárítás-jelző: -1 még nem volt szinkron, 0 inaktív, 1 aktív. */
    public int syncedParry = -1;

    public StaminaData() {
        this.stamina = CombatTweaksConfig.get().maxStamina;
    }
}

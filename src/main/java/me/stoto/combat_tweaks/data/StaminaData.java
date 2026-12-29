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

    /** A vanília ugrás-statisztikájának utolsó látott értéke (MIN_VALUE: még nem olvastuk). */
    public int lastJumpCount = Integer.MIN_VALUE;

    /** A MIN_VALUE jelzi, hogy még nem volt szinkron. */
    public int syncedStamina = Integer.MIN_VALUE;
    public int syncedMax = Integer.MIN_VALUE;

    public StaminaData() {
        this.stamina = CombatTweaksConfig.get().maxStamina;
    }
}

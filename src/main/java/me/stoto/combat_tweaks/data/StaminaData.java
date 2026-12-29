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

    /** A MIN_VALUE jelzi, hogy még nem volt szinkron. */
    public int syncedStamina = Integer.MIN_VALUE;
    public int syncedMax = Integer.MIN_VALUE;

    public StaminaData() {
        this.stamina = CombatTweaksConfig.get().maxStamina;
    }
}

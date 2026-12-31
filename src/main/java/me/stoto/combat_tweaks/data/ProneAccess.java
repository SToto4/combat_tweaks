package me.stoto.combat_tweaks.data;

/** A PlayerMixin által a Player-re kerülő, nem perzisztens fekvés-jelző elérése (kliensen és szerveren is). */
public interface ProneAccess {

    boolean combat_tweaks$isProne();

    void combat_tweaks$setProne(boolean prone);
}

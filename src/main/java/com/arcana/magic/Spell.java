package com.arcana.magic;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Hechizo registrable. Añadir uno nuevo = una subclase + una línea en ArcanaSpells. */
public abstract class Spell {
    private final float manaCost;
    private final int cooldownTicks;

    protected Spell(float manaCost, int cooldownTicks) {
        this.manaCost = manaCost;
        this.cooldownTicks = cooldownTicks;
    }

    public float manaCost() { return manaCost; }
    public int cooldownTicks() { return cooldownTicks; }

    /** Solo se llama en servidor. Devuelve true si el hechizo se lanzó (entonces se cobra maná y cooldown). */
    protected abstract boolean cast(Level level, Player caster);

    public final boolean tryCast(Level level, Player caster) {
        if (level.isClientSide) return false;
        var mana = ManaCapability.of(caster).resolve();
        if (mana.isEmpty()) return false;
        if (mana.get().mana() < manaCost) {
            caster.displayClientMessage(Component.translatable("message.arcana.no_mana"), true);
            return false;
        }
        if (!cast(level, caster)) return false;
        mana.get().spend(manaCost);
        return true;
    }
}

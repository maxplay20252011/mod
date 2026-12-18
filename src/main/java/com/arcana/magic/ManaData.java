package com.arcana.magic;

import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.util.INBTSerializable;

/** Maná de un jugador. Se persiste en NBT y se copia al morir. */
public class ManaData implements INBTSerializable<CompoundTag> {
    public static final float DEFAULT_MAX = 100f;
    public static final float REGEN_PER_TICK = 0.05f; // 1 maná/seg

    private float mana = DEFAULT_MAX;
    private float max = DEFAULT_MAX;

    public float mana() { return mana; }
    public float max() { return max; }
    public void setMax(float max) { this.max = Math.max(1f, max); mana = Math.min(mana, this.max); }

    /** Gasta maná si hay suficiente. */
    public boolean spend(float amount) {
        if (mana < amount) return false;
        mana -= amount;
        return true;
    }

    public void regen() { mana = Math.min(max, mana + REGEN_PER_TICK); }

    public void copyFrom(ManaData o) { max = o.max; mana = o.mana; }

    @Override public CompoundTag serializeNBT() {
        CompoundTag t = new CompoundTag();
        t.putFloat("mana", mana);
        t.putFloat("max", max);
        return t;
    }

    @Override public void deserializeNBT(CompoundTag t) {
        max = t.contains("max") ? t.getFloat("max") : DEFAULT_MAX;
        mana = t.contains("mana") ? Math.min(t.getFloat("mana"), max) : max;
    }
}

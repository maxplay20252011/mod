package com.arcana.entity;

import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;

/** Jefe del Observatorio hundido. Fase 2 al 50% de vida: invoca ahogados. */
public class DrownedAstronomer extends Drowned {
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.arcana.drowned_astronomer"),
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    private boolean enraged;

    public DrownedAstronomer(EntityType<DrownedAstronomer> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 50;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes()
                .add(Attributes.MAX_HEALTH, 120.0)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override protected boolean isSunSensitive() { return false; }
    @Override public boolean removeWhenFarAway(double dist) { return false; }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossEvent.setProgress(getHealth() / getMaxHealth());
        if (!enraged && getHealth() <= getMaxHealth() / 2f) {
            enraged = true;
            summonMinions();
        }
    }

    private void summonMinions() {
        if (!(level() instanceof ServerLevel sl)) return;
        level().playSound(null, blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.6f, 1.6f);
        for (int i = 0; i < 3; i++) {
            Drowned d = EntityType.DROWNED.create(sl);
            if (d == null) continue;
            d.moveTo(getX() + random.nextInt(5) - 2, getY(), getZ() + random.nextInt(5) - 2, random.nextFloat() * 360f, 0f);
            d.finalizeSpawn(sl, sl.getCurrentDifficultyAt(d.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
            sl.addFreshEntity(d);
        }
    }

    @Override public void startSeenByPlayer(ServerPlayer p) { super.startSeenByPlayer(p); bossEvent.addPlayer(p); }
    @Override public void stopSeenByPlayer(ServerPlayer p) { super.stopSeenByPlayer(p); bossEvent.removePlayer(p); }

    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putBoolean("Enraged", enraged); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); enraged = t.getBoolean("Enraged"); }
}

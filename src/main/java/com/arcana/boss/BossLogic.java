package com.arcana.boss;

import com.arcana.Arcana;
import com.arcana.content.SiteDefinition.Ability;
import com.arcana.content.SiteDefinition.BossSpec;
import com.mojang.logging.LogUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Convierte un mob vanilla en jefe a partir de un BossSpec y ejecuta sus habilidades por tick. */
@Mod.EventBusSubscriber(modid = Arcana.MOD_ID)
public final class BossLogic {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String KEY = "arcana_boss";
    private static final String STATE = "arcana_boss_state";
    private static final Map<UUID, BossSpec> SPECS = new ConcurrentHashMap<>();
    private static final Map<UUID, ServerBossEvent> BARS = new ConcurrentHashMap<>();

    private BossLogic() {}

    // ---------- aplicar ----------
    public static void apply(Mob mob, BossSpec spec) {
        CompoundTag t = mob.saveWithoutId(new CompoundTag());
        spec.lootTable().ifPresent(l -> t.putString("DeathLootTable", l.toString()));
        mob.load(t);
        setBase(mob, Attributes.MAX_HEALTH, spec.health());
        setBase(mob, Attributes.ATTACK_DAMAGE, spec.damage());
        setBase(mob, Attributes.ARMOR, spec.armor());
        mob.setHealth((float) spec.health());
        mob.setCustomName(Component.literal(spec.name()));
        mob.setCustomNameVisible(true);
        spec.equipment().forEach((slot, id) -> {
            EquipmentSlot s = slot(slot);
            var item = BuiltInRegistries.ITEM.getOptional(id);
            if (s == null || item.isEmpty()) { LOGGER.error("Equipo inválido {}={}", slot, id); return; }
            mob.setItemSlot(s, new ItemStack(item.get()));
            mob.setDropChance(s, 0f);
        });
        mob.setPersistenceRequired();
        Tag enc = BossSpec.CODEC.encodeStart(NbtOps.INSTANCE, spec).getOrThrow(false, LOGGER::error);
        mob.getPersistentData().put(KEY, enc);
    }

    private static void setBase(Mob m, net.minecraft.world.entity.ai.attributes.Attribute a, double v) {
        var inst = m.getAttribute(a);
        if (inst != null) inst.setBaseValue(v);
    }

    private static EquipmentSlot slot(String s) {
        return switch (s) {
            case "mainhand" -> EquipmentSlot.MAINHAND; case "offhand" -> EquipmentSlot.OFFHAND;
            case "head" -> EquipmentSlot.HEAD; case "chest" -> EquipmentSlot.CHEST;
            case "legs" -> EquipmentSlot.LEGS; case "feet" -> EquipmentSlot.FEET; default -> null;
        };
    }

    private static BossSpec specOf(Mob m) {
        if (!m.getPersistentData().contains(KEY)) return null;
        return SPECS.computeIfAbsent(m.getUUID(), u ->
                BossSpec.CODEC.parse(NbtOps.INSTANCE, m.getPersistentData().get(KEY)).resultOrPartial(LOGGER::error).orElse(null));
    }

    // ---------- eventos ----------
    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof Mob m) || !(m.level() instanceof ServerLevel sl) || !m.isAlive()) return;
        BossSpec spec = specOf(m);
        if (spec == null) return;
        ServerBossEvent bar = BARS.computeIfAbsent(m.getUUID(), u -> new ServerBossEvent(Component.literal(spec.name()), color(spec.color()), BossEvent.BossBarOverlay.PROGRESS));
        bar.setProgress(Math.max(0f, m.getHealth() / m.getMaxHealth()));
        if (m.tickCount % 10 == 0)
            for (ServerPlayer p : sl.players()) { if (p.distanceTo(m) <= 48) bar.addPlayer(p); else bar.removePlayer(p); }
        for (int i = 0; i < spec.abilities().size(); i++) ability(m, sl, spec.abilities().get(i), i);
    }

    @SubscribeEvent
    public static void xp(LivingExperienceDropEvent e) {
        if (e.getEntity() instanceof Mob m) { BossSpec s = specOf(m); if (s != null) e.setDroppedExperience(s.xp()); }
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent e) {
        if (e.getLevel().isClientSide) return;
        ServerBossEvent bar = BARS.remove(e.getEntity().getUUID());
        if (bar != null) bar.removeAllPlayers();
        if (e.getEntity().isRemoved()) SPECS.remove(e.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void stop(ServerStoppedEvent e) { BARS.clear(); SPECS.clear(); }

    private static BossEvent.BossBarColor color(String s) {
        try { return BossEvent.BossBarColor.valueOf(s.toUpperCase()); } catch (IllegalArgumentException ex) { return BossEvent.BossBarColor.RED; }
    }

    // ---------- habilidades ----------
    private static List<ServerPlayer> near(Mob m, ServerLevel sl, double r) {
        return sl.getEntitiesOfClass(ServerPlayer.class, m.getBoundingBox().inflate(r), p -> !p.isSpectator() && p.distanceTo(m) <= r);
    }

    private static void ability(Mob m, ServerLevel sl, Ability a, int idx) {
        long t = m.tickCount;
        int iv = Math.max(20, a.interval());
        switch (a.type()) {
            case "slam" -> {
                if (t % iv != 0) return;
                var ps = near(m, sl, a.radius());
                if (ps.isEmpty()) return;
                sl.playSound(null, m.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.8f, 0.7f);
                sl.sendParticles(ParticleTypes.EXPLOSION, m.getX(), m.getY() + 0.3, m.getZ(), 6, a.radius() / 3, 0.1, a.radius() / 3, 0);
                for (ServerPlayer p : ps) {
                    p.hurt(m.damageSources().mobAttack(m), (float) a.amount());
                    Vec3 d = p.position().subtract(m.position()).multiply(1, 0, 1).normalize();
                    p.push(d.x * 1.3, 0.6, d.z * 1.3);
                    p.hurtMarked = true;
                }
            }
            case "aura" -> {
                if (t % 20 != 0) return;
                var eff = a.effect().flatMap(BuiltInRegistries.MOB_EFFECT::getOptional);
                if (eff.isEmpty()) return;
                for (ServerPlayer p : near(m, sl, a.radius())) p.addEffect(new MobEffectInstance(eff.get(), 80, (int) a.amount()));
            }
            case "lightning" -> {
                if (t % iv != 0) return;
                int n = 0;
                for (ServerPlayer p : near(m, sl, a.radius())) {
                    if (n++ >= 2) break;
                    LightningBolt b = EntityType.LIGHTNING_BOLT.create(sl);
                    if (b != null) { b.moveTo(p.getX(), p.getY(), p.getZ()); sl.addFreshEntity(b); }
                }
            }
            case "teleport" -> {
                if (t % iv != 0 || m.getTarget() == null) return;
                var tg = m.getTarget();
                Vec3 to = tg.position().subtract(tg.getLookAngle().multiply(2, 0, 2));
                sl.sendParticles(ParticleTypes.PORTAL, m.getX(), m.getY() + 1, m.getZ(), 20, 0.3, 0.6, 0.3, 0.2);
                m.teleportTo(to.x, tg.getY(), to.z);
                sl.playSound(null, m.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1f, 1f);
            }
            case "pull" -> {
                if (t % iv != 0) return;
                for (ServerPlayer p : near(m, sl, a.radius())) {
                    Vec3 d = m.position().subtract(p.position()).multiply(1, 0, 1).normalize();
                    p.setDeltaMovement(p.getDeltaMovement().add(d.x * 0.9, 0.35, d.z * 0.9));
                    p.hurtMarked = true;
                }
            }
            case "fire" -> {
                if (t % iv != 0) return;
                var ps = near(m, sl, a.radius());
                if (ps.isEmpty()) return;
                sl.sendParticles(ParticleTypes.FLAME, m.getX(), m.getY() + 1, m.getZ(), 40, a.radius() / 3, 0.5, a.radius() / 3, 0.02);
                for (ServerPlayer p : ps) p.setSecondsOnFire((int) a.amount());
            }
            case "summon" -> summon(m, sl, a, idx, iv);
            default -> LOGGER.warn("Habilidad desconocida: {}", a.type());
        }
    }

    private static void summon(Mob m, ServerLevel sl, Ability a, int idx, int iv) {
        var type = a.entity().flatMap(BuiltInRegistries.ENTITY_TYPE::getOptional);
        if (type.isEmpty()) return;
        if (a.threshold() > 0) { // una sola vez al bajar de cierta vida
            CompoundTag st = m.getPersistentData().getCompound(STATE);
            String key = "s" + idx;
            if (st.getBoolean(key) || m.getHealth() > m.getMaxHealth() * a.threshold()) return;
            st.putBoolean(key, true);
            m.getPersistentData().put(STATE, st);
        } else {
            if (m.tickCount % iv != 0 || near(m, sl, a.radius()).isEmpty()) return;
            int alive = sl.getEntitiesOfClass(Mob.class, m.getBoundingBox().inflate(24), e -> e.getType() == type.get() && e != m).size();
            if (alive >= a.count() * 3) return;
        }
        sl.playSound(null, m.blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 1f, 0.8f);
        for (int i = 0; i < a.count(); i++) {
            if (!(type.get().create(sl) instanceof Mob s)) continue;
            s.moveTo(m.getX() + sl.random.nextInt(7) - 3, m.getY(), m.getZ() + sl.random.nextInt(7) - 3, sl.random.nextFloat() * 360f, 0f);
            s.finalizeSpawn(sl, sl.getCurrentDifficultyAt(s.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
            sl.addFreshEntity(s);
        }
    }
}

package com.arcana.magic;

import com.arcana.Arcana;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;
import java.util.function.Supplier;

public final class ArcanaSpells {
    public static final DeferredRegister<Spell> SPELLS = DeferredRegister.create(new ResourceLocation(Arcana.MOD_ID, "spells"), Arcana.MOD_ID);
    public static final Supplier<IForgeRegistry<Spell>> REGISTRY = SPELLS.makeRegistry(RegistryBuilder::new);

    public static final RegistryObject<Spell> ARCANE_BOLT = SPELLS.register("arcane_bolt", () -> new Spell(10f, 10) {
        @Override protected boolean cast(Level level, Player p) {
            Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), end = eye.add(look.scale(20));
            EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, p, eye, end,
                    p.getBoundingBox().expandTowards(look.scale(20)).inflate(1), e -> !e.isSpectator() && e.isPickable());
            if (hit != null && hit.getEntity() instanceof LivingEntity target) {
                target.hurt(p.damageSources().indirectMagic(p, p), 6f);
                end = hit.getLocation();
            }
            ServerLevel sl = (ServerLevel) level;
            int steps = (int) (eye.distanceTo(end) * 2);
            for (int i = 0; i <= steps; i++) {
                Vec3 pt = eye.lerp(end, steps == 0 ? 0 : (double) i / steps);
                sl.sendParticles(ParticleTypes.ENCHANT, pt.x, pt.y, pt.z, 1, 0, 0, 0, 0);
            }
            return true;
        }
    });

    public static final RegistryObject<Spell> BLINK = SPELLS.register("blink", () -> new Spell(20f, 40) {
        @Override protected boolean cast(Level level, Player p) {
            Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), end = eye.add(look.scale(8));
            BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            Vec3 dest = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation().subtract(look.scale(0.5));
            p.teleportTo(dest.x, dest.y - p.getEyeHeight(), dest.z);
            p.fallDistance = 0;
            return true;
        }
    });

    public static final RegistryObject<Spell> MEND = SPELLS.register("mend", () -> new Spell(25f, 60) {
        @Override protected boolean cast(Level level, Player p) {
            if (p.getHealth() >= p.getMaxHealth()) return false; // no cobrar si no hace nada
            p.heal(6f);
            ((ServerLevel) level).sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 8, 0.4, 0.5, 0.4, 0);
            return true;
        }
    });

    private ArcanaSpells() {}

    public static void register(IEventBus bus) { SPELLS.register(bus); }
}

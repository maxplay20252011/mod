package com.arcana.worldgen;

import com.arcana.content.SiteDefinition;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ServerLevelAccessor;
import org.slf4j.Logger;

/** Genérico: instancia jefes y guardias de cualquier SiteDefinition. Lo reutilizan las 100 estructuras. */
public final class SitePopulator {
    private static final Logger LOGGER = LogUtils.getLogger();
    private SitePopulator() {}

    public static void populate(ServerLevelAccessor level, SiteDefinition def, BlockPos bossPos, BlockPos guardCenter, int guardRadius, RandomSource rnd) {
        for (SiteDefinition.Boss b : def.bosses()) for (int i = 0; i < b.count(); i++) spawn(level, b.entity(), bossPos.offset(i * 2, 0, 0), rnd, b.spec());
        for (SiteDefinition.Guard g : def.guards()) {
            int n = g.min() + rnd.nextInt(Math.max(1, g.max() - g.min() + 1));
            for (int i = 0; i < n; i++) {
                BlockPos p = guardCenter.offset(rnd.nextInt(guardRadius * 2 + 1) - guardRadius, 0, rnd.nextInt(guardRadius * 2 + 1) - guardRadius);
                spawn(level, g.entity(), p, rnd, java.util.Optional.empty());
            }
        }
    }

    private static void spawn(ServerLevelAccessor level, net.minecraft.resources.ResourceLocation id, BlockPos pos, RandomSource rnd, java.util.Optional<SiteDefinition.BossSpec> spec) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
        if (type == null) { LOGGER.error("Entidad desconocida en site: {}", id); return; }
        if (!(type.create(level.getLevel()) instanceof Mob mob)) { LOGGER.error("{} no es un Mob", id); return; }
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, rnd.nextFloat() * 360f, 0f);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null, null);
        mob.setPersistenceRequired();
        spec.ifPresent(sp -> com.arcana.boss.BossLogic.apply(mob, sp));
        level.addFreshEntityWithPassengers(mob);
    }
}

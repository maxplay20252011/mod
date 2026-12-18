package com.arcana.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** Coloca cualquier estructura registrada exactamente en una posición, ignorando bioma y espaciado. */
public final class StructurePlacer {
    private StructurePlacer() {}

    /** @return null si salió bien, o el mensaje de error. */
    public static Component place(ServerLevel level, ResourceLocation id, BlockPos pos) {
        Structure structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(id);
        if (structure == null) return Component.translatable("message.arcana.unknown_site", id.toString());
        ChunkGenerator gen = level.getChunkSource().getGenerator();
        StructureStart start;
        ManualPlacement.set(pos);
        try {
            start = structure.generate(level.registryAccess(), gen, gen.getBiomeSource(), level.getChunkSource().randomState(),
                    level.getStructureManager(), level.getSeed(), new ChunkPos(pos), 0, level, b -> true);
        } finally {
            ManualPlacement.clear();
        }
        if (!start.isValid()) return Component.translatable("message.arcana.place_failed", id.toString());
        BoundingBox bb = start.getBoundingBox();
        ChunkPos min = new ChunkPos(SectionPos.blockToSectionCoord(bb.minX()), SectionPos.blockToSectionCoord(bb.minZ()));
        ChunkPos max = new ChunkPos(SectionPos.blockToSectionCoord(bb.maxX()), SectionPos.blockToSectionCoord(bb.maxZ()));
        ChunkPos.rangeClosed(min, max).forEach(c -> level.getChunk(c.x, c.z)); // fuerza carga/generación
        ChunkPos.rangeClosed(min, max).forEach(c -> start.placeInChunk(level, level.structureManager(), gen, level.getRandom(),
                new BoundingBox(c.getMinBlockX(), level.getMinBuildHeight(), c.getMinBlockZ(), c.getMaxBlockX(), level.getMaxBuildHeight(), c.getMaxBlockZ()), c));
        return null;
    }
}

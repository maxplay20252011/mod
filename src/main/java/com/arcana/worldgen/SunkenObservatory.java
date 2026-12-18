package com.arcana.worldgen;

import com.arcana.Arcana;
import com.arcana.content.SiteDefinition;
import com.arcana.content.SiteManager;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import java.util.Optional;

/** Estructura piloto: Observatorio hundido (océano profundo). Construcción procedural + población vía SiteDefinition. */
public class SunkenObservatory extends Structure {
    public static final ResourceLocation SITE_ID = new ResourceLocation(Arcana.MOD_ID, "sunken_observatory");
    public static final Codec<SunkenObservatory> CODEC = simpleCodec(SunkenObservatory::new);
    private static final int R = 9;

    public SunkenObservatory(StructureSettings settings) { super(settings); }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int x, y, z;
        if (ManualPlacement.active()) { // colocación manual: anclaje exacto, sin comprobar bioma ni profundidad
            x = ManualPlacement.origin().getX(); y = ManualPlacement.origin().getY(); z = ManualPlacement.origin().getZ();
        } else {
            x = ctx.chunkPos().getMiddleBlockX(); z = ctx.chunkPos().getMiddleBlockZ();
            y = ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
            if (y > 40) return Optional.empty(); // solo fondo marino profundo
        }
        final int fx = x, fy = y, fz = z;
        return Optional.of(new GenerationStub(new BlockPos(fx, fy, fz), b -> b.addPiece(new Piece(fx, fy, fz))));
    }

    @Override public StructureType<?> type() { return Registry.TYPE.get(); }

    public static final class Registry {
        public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, Arcana.MOD_ID);
        public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, Arcana.MOD_ID);
        public static final RegistryObject<StructureType<SunkenObservatory>> TYPE = TYPES.register("sunken_observatory", () -> () -> CODEC);
        public static final RegistryObject<StructurePieceType> PIECE = PIECES.register("sunken_observatory", () -> (StructurePieceType) (ctx, tag) -> new Piece(tag));
        public static void register(IEventBus bus) { TYPES.register(bus); PIECES.register(bus); }
    }

    public static class Piece extends StructurePiece {
        private final int cx, floor, cz;

        public Piece(int cx, int floor, int cz) {
            super(Registry.PIECE.get(), 0, new BoundingBox(cx - R - 1, floor - 5, cz - R - 1, cx + R + 1, floor + 9, cz + R + 1));
            this.cx = cx; this.floor = floor; this.cz = cz;
        }

        public Piece(CompoundTag t) {
            super(Registry.PIECE.get(), t);
            cx = t.getInt("cx"); floor = t.getInt("floor"); cz = t.getInt("cz");
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag t) {
            t.putInt("cx", cx); t.putInt("floor", floor); t.putInt("cz", cz);
        }

        private static BlockState wl(net.minecraft.world.level.block.Block b) {
            return b.defaultBlockState().trySetValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, true);
        }

        private static int hash(int x, int y, int z) {
            return Math.floorMod((x * 73856093) ^ (y * 19349663) ^ (z * 83492791), 1000);
        }

        /** null = no tocar el bloque. dy relativo a la cima de la plataforma. Determinista por posición. */
        private static BlockState blockAt(int dx, int dy, int dz) {
            double r = Math.sqrt(dx * dx + dz * dz);
            int h = hash(dx, dy, dz);
            if (r > R + 0.5) return null;
            if (dy >= -4 && dy <= -1) return Blocks.DARK_PRISMARINE.defaultBlockState(); // cimiento
            if (dy == 0) { // suelo con taracea
                if (r >= 4.2 && r < 5.2) return Blocks.OXIDIZED_CUT_COPPER.defaultBlockState();
                if (r < 2.5) return Blocks.DARK_PRISMARINE.defaultBlockState();
                if (h % 11 == 0) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
                return ((dx + dz) & 1) == 0 ? Blocks.PRISMARINE_BRICKS.defaultBlockState() : Blocks.DARK_PRISMARINE.defaultBlockState();
            }
            if (dy >= 1 && dy <= 6) {
                boolean entrance = dz > 0 && Math.abs(dx) <= 1;
                if (r >= 7.5) { // muro
                    if (entrance && dy <= 3) return Blocks.WATER.defaultBlockState();
                    if (dy == 3 && ((dx + dz) % 4 == 0)) return Blocks.SEA_LANTERN.defaultBlockState();
                    if ((dy == 4 || dy == 5) && (dx % 4 == 0 || dz % 4 == 0)) return Blocks.GLASS.defaultBlockState(); // vidrieras
                    return h % 7 == 0 ? Blocks.PRISMARINE.defaultBlockState() : Blocks.PRISMARINE_BRICKS.defaultBlockState();
                }
                // telescopio central
                if (r < 1.5) {
                    if (dy <= 4) return Blocks.DARK_PRISMARINE.defaultBlockState();
                    if (dy == 5) return (dx == 0 && dz == 0) ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.WATER.defaultBlockState();
                    if (dy == 6 && dx == 0 && dz == 0) return wl(Blocks.LIGHTNING_ROD);
                    return Blocks.WATER.defaultBlockState();
                }
                // columnas en las diagonales
                if (Math.abs(dx) == 5 && Math.abs(dz) == 5)
                    return dy == 6 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.PRISMARINE.defaultBlockState();
                // biblioteca: anillo de estanterías pegado al muro, con hueco en la entrada
                if (r >= 6.2 && dy <= 3 && !(dz > 0 && Math.abs(dx) <= 2)) {
                    if (dy == 1 || h % 4 != 0) return Blocks.BOOKSHELF.defaultBlockState();
                    return Blocks.WATER.defaultBlockState();
                }
                // mobiliario del astrónomo
                if (dy == 1) {
                    if (dx == -4 && dz == 0) return Blocks.ENCHANTING_TABLE.defaultBlockState();
                    if (dx == 0 && dz == -4) return wl(Blocks.LECTERN);
                    if (dx == -3 && dz == 3) return wl(Blocks.BARREL);
                    if (r > 2.5 && r < 6.2) {
                        if (h % 9 == 0) return Blocks.SEA_PICKLE.defaultBlockState().trySetValue(net.minecraft.world.level.block.SeaPickleBlock.PICKLES, 1 + h % 4);
                        if (h % 9 == 1) return Blocks.BRAIN_CORAL.defaultBlockState();
                        if (h % 9 == 2) return Blocks.FIRE_CORAL_FAN.defaultBlockState();
                        if (h % 9 == 3) return Blocks.TUBE_CORAL.defaultBlockState();
                    }
                }
                // iluminación colgante: aros de linternas con cadenas
                if (r >= 4.4 && r < 5.4 && ((dx + dz) % 3 == 0)) {
                    if (dy == 6) return Blocks.SEA_LANTERN.defaultBlockState();
                    if (dy == 5 && h % 2 == 0) return wl(Blocks.CHAIN);
                }
                return Blocks.WATER.defaultBlockState();
            }
            if (dy == 7) return r <= 3 ? Blocks.GLASS.defaultBlockState() : Blocks.PRISMARINE_BRICKS.defaultBlockState();
            return null;
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager sm, ChunkGenerator gen, RandomSource rnd, BoundingBox chunkBB, net.minecraft.world.level.ChunkPos cp, BlockPos pivot) {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int x = cx - R; x <= cx + R; x++) for (int z = cz - R; z <= cz + R; z++) {
                for (int dy = -4; dy <= 7; dy++) {
                    pos.set(x, floor + dy, z);
                    if (!chunkBB.isInside(pos)) continue;
                    BlockState s = blockAt(x - cx, dy, z - cz);
                    if (s != null) level.setBlock(pos, s, 2);
                }
            }
            BlockPos chest = new BlockPos(cx + 5, floor + 1, cz);
            if (chunkBB.isInside(chest)) {
                level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.WATERLOGGED, true), 2);
                SiteDefinition def = SiteManager.INSTANCE.all().get(SITE_ID);
                if (def != null && level.getBlockEntity(chest) instanceof RandomizableContainerBlockEntity c)
                    c.setLootTable(def.lootTable(), rnd.nextLong());
            }
            BlockPos bossPos = new BlockPos(cx + 3, floor + 1, cz);
            if (chunkBB.isInside(bossPos)) {
                SiteDefinition def = SiteManager.INSTANCE.all().get(SITE_ID);
                if (def != null) SitePopulator.populate(level, def, bossPos, new BlockPos(cx, floor + 1, cz), 5, rnd);
            }
        }
    }
}

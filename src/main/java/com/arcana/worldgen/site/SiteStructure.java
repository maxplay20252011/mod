package com.arcana.worldgen.site;

import com.arcana.Arcana;
import com.arcana.content.SiteDefinition;
import com.arcana.content.SiteManager;
import com.arcana.worldgen.ManualPlacement;
import com.arcana.worldgen.SitePopulator;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import java.util.List;
import java.util.Optional;

/** Estructura genérica "arcana:site": se construye a partir del Build del SiteDefinition referenciado. */
public class SiteStructure extends Structure {
    public static final Codec<SiteStructure> CODEC = RecordCodecBuilder.<SiteStructure>mapCodec(i -> i.group(
            Structure.settingsCodec(i),
            ResourceLocation.CODEC.fieldOf("site").forGetter(s -> s.site)).apply(i, SiteStructure::new)).codec();

    private final ResourceLocation site;

    public SiteStructure(StructureSettings settings, ResourceLocation site) { super(settings); this.site = site; }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        SiteDefinition def = SiteManager.INSTANCE.all().get(site);
        if (def == null || def.build().isEmpty()) return Optional.empty();
        SiteDefinition.Build b = def.build().get();
        Archetype a = Archetypes.get(b.archetype());
        if (a == null) return Optional.empty();
        int cx, cz, floor, sd = 0;
        if (ManualPlacement.active()) {
            BlockPos o = ManualPlacement.origin();
            cx = o.getX(); cz = o.getZ();
            if (a.underground()) { sd = b.depth(); floor = o.getY() - sd; } else floor = o.getY();
        } else {
            cx = ctx.chunkPos().getMiddleBlockX(); cz = ctx.chunkPos().getMiddleBlockZ();
            int sea = ctx.chunkGenerator().getSeaLevel();
            int surf = height(ctx, cx, cz);
            // Filtro barato antes de las muestras de altura restantes (cada una monta un NoiseChunk): sin esto, un
            // /locate en biomas raros evalúa 9 columnas de ruido por candidato y el servidor llega a colgarse.
            if (!biomes().contains(ctx.biomeSource().getNoiseBiome(
                    QuartPos.fromBlock(cx), QuartPos.fromBlock(surf), QuartPos.fromBlock(cz), ctx.randomState().sampler()))) {
                return Optional.empty();
            }
            if (a.underground()) {
                int shaft = height(ctx, cx, cz + 15);
                floor = surf - b.depth();
                sd = shaft - floor;
                if (surf <= sea + 2 || floor < ctx.heightAccessor().getMinBuildHeight() + 12 || sd < 4) return Optional.empty();
            } else {
                int hx = a.halfX(b), hz = a.halfZ(b), min = Integer.MAX_VALUE, max = Integer.MIN_VALUE, sum = 0, n = 0;
                for (int sx = -1; sx <= 1; sx++) for (int sz = -1; sz <= 1; sz++) {
                    int y = sx == 0 && sz == 0 ? surf : height(ctx, cx + sx * (hx - 1), cz + sz * (hz - 1));
                    min = Math.min(min, y); max = Math.max(max, y); sum += y; n++;
                }
                if (min <= sea || max - min > 7) return Optional.empty(); // ni bajo el agua ni en laderas bruscas
                floor = Math.round((float) sum / n);
            }
        }
        final int fx = cx, ff = floor, fz = cz, fsd = sd;
        return Optional.of(new GenerationStub(new BlockPos(fx, ff, fz), builder -> builder.addPiece(new Piece(site, a, b, fx, ff, fz, fsd))));
    }

    private static int height(GenerationContext ctx, int x, int z) {
        return ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
    }

    @Override public StructureType<?> type() { return Registry.TYPE.get(); }

    public static final class Registry {
        public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, Arcana.MOD_ID);
        public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, Arcana.MOD_ID);
        public static final RegistryObject<StructureType<SiteStructure>> TYPE = TYPES.register("site", () -> () -> CODEC);
        public static final RegistryObject<StructurePieceType> PIECE = PIECES.register("site", () -> (StructurePieceType) (ctx, tag) -> new Piece(tag));
        public static void register(IEventBus bus) { TYPES.register(bus); PIECES.register(bus); }
    }

    public static class Piece extends StructurePiece {
        private final ResourceLocation site;
        private final int cx, floor, cz, sd;

        Piece(ResourceLocation site, Archetype a, SiteDefinition.Build b, int cx, int floor, int cz, int sd) {
            super(Registry.PIECE.get(), 0, new BoundingBox(cx - a.halfX(b), floor - 11, cz - a.halfZ(b), cx + a.halfX(b), floor + a.height(b, sd), cz + a.halfZ(b)));
            this.site = site; this.cx = cx; this.floor = floor; this.cz = cz; this.sd = sd;
        }

        public Piece(CompoundTag t) {
            super(Registry.PIECE.get(), t);
            site = new ResourceLocation(t.getString("site"));
            cx = t.getInt("cx"); floor = t.getInt("floor"); cz = t.getInt("cz"); sd = t.getInt("sd");
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag t) {
            t.putString("site", site.toString());
            t.putInt("cx", cx); t.putInt("floor", floor); t.putInt("cz", cz); t.putInt("sd", sd);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager sm, ChunkGenerator gen, RandomSource rnd, BoundingBox chunkBB, ChunkPos cp, BlockPos pivot) {
            SiteDefinition def = SiteManager.INSTANCE.all().get(site);
            if (def == null || def.build().isEmpty()) return;
            SiteDefinition.Build b = def.build().get();
            Archetype a = Archetypes.get(b.archetype());
            if (a == null) return;
            Resolved r = Resolved.of(b);
            BoundingBox box = getBoundingBox();
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            int x0 = Math.max(box.minX(), chunkBB.minX()), x1 = Math.min(box.maxX(), chunkBB.maxX());
            int z0 = Math.max(box.minZ(), chunkBB.minZ()), z1 = Math.min(box.maxZ(), chunkBB.maxZ());
            int y0 = Math.max(box.minY(), chunkBB.minY()), y1 = Math.min(box.maxY(), chunkBB.maxY());
            for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int y = y0; y <= y1; y++) {
                BlockState s = a.block(r, b, x - cx, y - floor, z - cz, sd);
                if (s != null) level.setBlock(pos.set(x, y, z), s, 2);
            }
            List<BlockPos> chests = a.chests(b, sd);
            for (int i = 0; i < Math.min(b.chests(), chests.size()); i++) {
                BlockPos rel = chests.get(i), p = new BlockPos(cx + rel.getX(), floor + rel.getY(), cz + rel.getZ());
                if (!chunkBB.isInside(p)) continue;
                level.setBlock(p, Blocks.CHEST.defaultBlockState(), 2);
                if (level.getBlockEntity(p) instanceof RandomizableContainerBlockEntity c) c.setLootTable(def.lootTable(), rnd.nextLong());
            }
            BlockPos boss = new BlockPos(cx + a.boss(b).getX(), floor + a.boss(b).getY(), cz + a.boss(b).getZ());
            if (chunkBB.isInside(boss)) {
                BlockPos g = a.guardCenter(b);
                SitePopulator.populate(level, def, boss, new BlockPos(cx + g.getX(), floor + g.getY(), cz + g.getZ()), a.guardRadius(b), rnd);
            }
        }
    }
}

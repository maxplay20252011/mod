package com.arcana.portal;

import com.arcana.Arcana;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.arcana.ArcanaRegistries;
import java.util.function.Function;

/** Detección de marcos, ignición, viaje y construcción del portal de llegada. */
@Mod.EventBusSubscriber(modid = Arcana.MOD_ID)
public final class ArcanePortals {
    public static final ResourceKey<Level> UMBRAL = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(Arcana.MOD_ID, "umbral_realm"));
    private static final int FLAGS = 2 | 16; // sin actualizar formas vecinas mientras se construye
    private static final int SEARCH_RADIUS = 8;

    private ArcanePortals() {}

    // ---------- ignición ----------
    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock e) {
        Level level = e.getLevel();
        ItemStack stack = e.getItemStack();
        if (e.getHand() != InteractionHand.MAIN_HAND || !stack.is(ArcanaRegistries.ARCANE_SHARD.get())) return;
        if (!level.getBlockState(e.getPos()).is(ArcanaBlocks.ARCANE_FRAME.get())) return;
        if (level.isClientSide) return;
        if (tryIgnite(level, e.getPos().relative(e.getFace()))) {
            if (!e.getEntity().isCreative()) stack.shrink(1);
            e.setCanceled(true);
            e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        }
    }

    public static boolean tryIgnite(Level level, BlockPos start) {
        for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            int[] r = detect(level, start, axis); // {x,y,z,w,h}
            if (r == null) continue;
            Direction along = Direction.get(Direction.AxisDirection.POSITIVE, axis);
            BlockPos bl = new BlockPos(r[0], r[1], r[2]);
            BlockState portal = ArcanaBlocks.ARCANE_PORTAL.get().defaultBlockState().setValue(ArcanePortalBlock.AXIS, axis);
            for (int x = 0; x < r[3]; x++) for (int y = 0; y < r[4]; y++) level.setBlock(bl.relative(along, x).above(y), portal, FLAGS);
            return true;
        }
        return false;
    }

    private static boolean frame(Level l, BlockPos p) { return l.getBlockState(p).is(ArcanaBlocks.ARCANE_FRAME.get()); }
    private static boolean air(Level l, BlockPos p) { return l.getBlockState(p).isAir(); }

    /** Marco rectangular de interior 2..21 x 3..21 todo de arcane_frame (esquinas opcionales). */
    static int[] detect(Level l, BlockPos start, Direction.Axis axis) {
        Direction along = Direction.get(Direction.AxisDirection.POSITIVE, axis);
        if (!air(l, start)) return null;
        BlockPos p = start;
        for (int i = 0; i < 22 && air(l, p.below()); i++) p = p.below();
        if (!frame(l, p.below())) return null;
        for (int i = 0; i < 22 && air(l, p.relative(along.getOpposite())); i++) p = p.relative(along.getOpposite());
        if (!frame(l, p.relative(along.getOpposite()))) return null;
        int w = 0; while (w < 22 && air(l, p.relative(along, w))) w++;
        if (w < 2 || w > 21 || !frame(l, p.relative(along, w))) return null;
        int h = 0; while (h < 22 && air(l, p.above(h))) h++;
        if (h < 3 || h > 21 || !frame(l, p.above(h))) return null;
        for (int x = 0; x < w; x++) {
            if (!frame(l, p.relative(along, x).below()) || !frame(l, p.relative(along, x).above(h))) return null;
            for (int y = 0; y < h; y++) if (!air(l, p.relative(along, x).above(y))) return null;
        }
        for (int y = 0; y < h; y++)
            if (!frame(l, p.relative(along.getOpposite()).above(y)) || !frame(l, p.relative(along, w).above(y))) return null;
        return new int[]{p.getX(), p.getY(), p.getZ(), w, h};
    }

    // ---------- viaje ----------
    public static void travel(Entity e, ServerLevel from, BlockPos portalPos) {
        ResourceKey<Level> destKey = from.dimension() == UMBRAL ? Level.OVERWORLD : UMBRAL;
        ServerLevel dest = from.getServer().getLevel(destKey);
        if (dest == null) return;
        BlockPos src = portalPos;
        ITeleporter tp = new ITeleporter() {
            @Override
            public PortalInfo getPortalInfo(Entity entity, ServerLevel destWorld, Function<ServerLevel, PortalInfo> defaultInfo) {
                Vec3 pos = arrival(destWorld, src);
                return new PortalInfo(pos, Vec3.ZERO, entity.getYRot(), entity.getXRot());
            }
        };
        Entity moved = e.changeDimension(dest, tp);
        if (moved != null) moved.setPortalCooldown(moved.getDimensionChangingDelay());
    }

    /** Busca un portal arcano cerca de las mismas X/Z (1:1); si no hay, construye uno con plataforma. */
    static Vec3 arrival(ServerLevel dest, BlockPos src) {
        int x = src.getX(), z = src.getZ();
        dest.getChunk(x >> 4, z >> 4);
        int surf = dest.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos best = null; double bd = Double.MAX_VALUE;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx++) for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz++)
            for (int y = dest.getMinBuildHeight(); y < dest.getMaxBuildHeight(); y++) { // toda la columna: el portal puede estar en cueva o montaña
                m.set(x + dx, y, z + dz);
                if (dest.getBlockState(m).is(ArcanaBlocks.ARCANE_PORTAL.get())) {
                    double d = m.distSqr(new BlockPos(x, surf, z));
                    if (d < bd) { bd = d; best = m.immutable(); }
                }
            }
        if (best != null) {
            while (dest.getBlockState(best.below()).is(ArcanaBlocks.ARCANE_PORTAL.get())) best = best.below();
            return new Vec3(best.getX() + 0.5, best.getY(), best.getZ() + 0.5);
        }
        return build(dest, new BlockPos(x, surf, z));
    }

    /** Plataforma 7x7 + marco 2x3 (eje X) con portal. Devuelve el punto de llegada. */
    public static Vec3 build(ServerLevel level, BlockPos base) {
        int y0 = base.getY(), bx = base.getX(), z = base.getZ();
        for (int dx = -3; dx <= 4; dx++) for (int dz = -3; dz <= 3; dz++) {
            level.setBlock(new BlockPos(bx + dx, y0 - 1, z + dz), Blocks.PRISMARINE_BRICKS.defaultBlockState(), FLAGS);
            for (int dy = 0; dy <= 5; dy++) level.setBlock(new BlockPos(bx + dx, y0 + dy, z + dz), Blocks.AIR.defaultBlockState(), FLAGS);
        }
        BlockState frame = ArcanaBlocks.ARCANE_FRAME.get().defaultBlockState();
        for (int dy = -1; dy <= 3; dy++) { level.setBlock(new BlockPos(bx - 1, y0 + dy, z), frame, FLAGS); level.setBlock(new BlockPos(bx + 2, y0 + dy, z), frame, FLAGS); }
        for (int dx = 0; dx <= 1; dx++) { level.setBlock(new BlockPos(bx + dx, y0 - 1, z), frame, FLAGS); level.setBlock(new BlockPos(bx + dx, y0 + 3, z), frame, FLAGS); }
        BlockState portal = ArcanaBlocks.ARCANE_PORTAL.get().defaultBlockState().setValue(ArcanePortalBlock.AXIS, Direction.Axis.X);
        for (int dx = 0; dx <= 1; dx++) for (int dy = 0; dy <= 2; dy++) level.setBlock(new BlockPos(bx + dx, y0 + dy, z), portal, FLAGS);
        return new Vec3(bx + 0.5, y0, z + 0.5);
    }
}

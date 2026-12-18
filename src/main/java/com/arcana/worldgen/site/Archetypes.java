package com.arcana.worldgen.site;

import com.arcana.content.SiteDefinition.Build;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class Archetypes {
    private static final Map<String, Archetype> ALL = Map.of("tower", new Tower(), "hall", new Hall(), "crypt", new Crypt(), "courtyard", new Courtyard());
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private Archetypes() {}

    public static Archetype get(String id) { return ALL.get(id); }

    static int hash(int x, int y, int z) { return Math.floorMod((x * 73856093) ^ (y * 19349663) ^ (z * 83492791), 1000000); }

    static BlockState wallVar(Resolved r, int h) {
        if (h % 9 == 0) return r.wallCrack;
        if (h % 5 == 0) return r.wallAlt;
        return r.wall;
    }

    static BlockState floorPat(Resolved r, int dx, int dz) { return ((dx + dz) & 1) == 0 ? r.floor : r.floorAlt; }

    static BlockState ladder(Direction facing) { return Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, facing); }

    /** Pila vertical: l[local-1] si existe. */
    static BlockState stackAt(List<BlockState> l, int local) { return local >= 1 && local <= l.size() ? l.get(local - 1) : null; }

    // =====================================================================================
    // TORRE: planta circular, N plantas de 6 de alto, escalera de mano, cúpula cónica.
    // =====================================================================================
    static final class Tower implements Archetype {
        int R(Build b) { return Math.max(5, b.radius() == 0 ? 6 : b.radius()); }
        int F(Build b) { return Math.max(2, b.floors()); }
        @Override public int halfX(Build b) { return R(b) + 1; }
        @Override public int halfZ(Build b) { return R(b) + 1; }
        @Override public int height(Build b, int sd) { return 6 * F(b) + R(b) + 4; }
        @Override public boolean underground() { return false; }

        @Override
        public BlockState block(Resolved r, Build b, int dx, int dy, int dz, int sd) {
            int R = R(b), F = F(b), top = 6 * F;
            double rr = Math.sqrt(dx * dx + dz * dz);
            if (rr > R + 0.5) return null;
            if (dy < 0) return dy >= -10 ? r.foundation : null;
            int h = hash(dx, dy, dz);
            if (dy > top) { // cúpula cónica
                int k = dy - top;
                double max = (R + 1.0) * (1.0 - (double) k / (R + 3));
                if (max <= 0) return null;
                if (rr <= max && rr > max - 1.7) return r.roof;
                return rr <= max - 1.7 ? AIR : null;
            }
            int level = dy / 6, local = dy % 6;
            boolean doorZone = dz > 0 && Math.abs(dx) <= 1;
            if (rr >= R - 1.0) { // muro
                if (doorZone && dy >= 1 && dy <= 3) return AIR;
                if (doorZone && dy == 4) return r.trim;
                if (local == 0) return r.trim;
                if ((local == 3 || local == 4) && Math.floorMod(dx + dz, 4) == 0 && !(dy < 6 && dz > 0 && Math.abs(dx) <= 2)) return r.window;
                if (local == 2 && Math.floorMod(dx + 3 * dz, 7) == 0) return r.light;
                return wallVar(r, h);
            }
            boolean ladder = dx == R - 2 && dz == 0;
            if (local == 0) { // forjado
                if (dy == top) return r.roof;
                if (level >= 1 && ladder) return ladder(Direction.WEST);
                return floorPat(r, dx, dz);
            }
            if (ladder) return ladder(Direction.WEST);
            boolean topFloor = level == F - 1;
            boolean nearDoor = level == 0 && dz > 0 && Math.abs(dx) <= 2;
            boolean nearLadder = dx >= R - 4 && Math.abs(dz) <= 1;
            if (dx == 0 && dz == 0) {
                BlockState c = stackAt(level == 0 ? r.center : topFloor ? r.dais : List.of(), local);
                if (c != null) return c;
            }
            if (local == 1 && r.carpet != null && rr < R - 2.5 && (level == 0 || topFloor) && (dx == 0 || dz == 0) && !(dx == 0 && dz == 0)) return r.carpet;
            if (local == 1 && rr >= R - 2.6 && !nearDoor && !nearLadder) { BlockState s = r.scatter(r.edgeD, h); if (s != null) return s; }
            if (local == 1 && rr < R - 2.6 && !nearDoor) { BlockState s = r.scatter(r.floorD, h * 3 + 1); if (s != null) return s; }
            if (local == 5 && Math.floorMod(dx + dz, 3) == 0 && !nearLadder) { BlockState s = r.scatter(r.ceilD, h * 5 + 2); if (s != null) return s; }
            return AIR;
        }

        @Override public List<BlockPos> chests(Build b, int sd) {
            int R = R(b), F = F(b);
            List<BlockPos> l = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                int level = 1 + (i % (F - 1));
                int side = ((i / (F - 1)) % 2 == 0) ? 2 : -2;
                l.add(new BlockPos(-(R - 3), 6 * level + 1, side));
            }
            return l;
        }
        @Override public BlockPos boss(Build b) { return new BlockPos(2, 6 * (F(b) - 1) + 1, 2); }
        @Override public BlockPos guardCenter(Build b) { return new BlockPos(0, 1, 0); }
        @Override public int guardRadius(Build b) { return R(b) - 3; }
    }

    // =====================================================================================
    // SALA: nave rectangular con naves laterales, columnas, estrado elevado al fondo y tejado plano almenado.
    // =====================================================================================
    static final class Hall implements Archetype {
        static final int W = 7;
        int hx(Build b) { return b.halfX() == 0 ? 9 : b.halfX(); }
        int hz(Build b) { return b.halfZ() == 0 ? 13 : b.halfZ(); }
        @Override public int halfX(Build b) { return hx(b); }
        @Override public int halfZ(Build b) { return hz(b); }
        @Override public int height(Build b, int sd) { return W + 3; }
        @Override public boolean underground() { return false; }

        int surf(Build b, int dz) { int hz = hz(b); return dz <= -hz + 3 ? 2 : dz <= -hz + 5 ? 1 : 0; }

        @Override
        public BlockState block(Resolved r, Build b, int dx, int dy, int dz, int sd) {
            int hx = hx(b), hz = hz(b);
            int ax = Math.abs(dx), az = Math.abs(dz);
            if (ax > hx || az > hz) return null;
            if (dy < 0) return dy >= -10 ? r.foundation : null;
            int h = hash(dx, dy, dz);
            if (dy == W + 1) return r.roof;
            if (dy == W + 2) return (ax == hx || az == hz) && ((dx + dz) & 1) == 0 ? r.wallAlt : null;
            if (dy > W + 2) return null;
            boolean edge = ax == hx || az == hz;
            if (edge) {
                if (dy == 0) return r.trim;
                boolean door = dz == hz && ax <= 2 && (dy <= 3 || (dy == 4 && ax <= 1));
                if (door) return AIR;
                if (dz == hz && ax == 3 && dy <= 5) return r.pillar;
                boolean winX = ax == hx && Math.floorMod(dz, 4) == 0 && az < hz - 1;
                boolean winZ = az == hz && Math.floorMod(dx, 4) == 0 && ax < hx - 1 && !(dz == hz && ax <= 3);
                if ((dy == 4 || dy == 5) && (winX || winZ)) return r.window;
                if (dy == W) return r.trim;
                return wallVar(r, h);
            }
            int s = surf(b, dz);
            if (dy <= s) {
                if (dy == s && s > 0 && (dz == -hz + 5 || dz == -hz + 3)) return r.trim; // contrahuella del estrado
                return dy == s ? floorPat(r, dx, dz) : r.floor;
            }
            boolean pillarCol = ax == hx - 3 && Math.floorMod(dz + hz, 4) == 0 && az < hz - 1;
            if (pillarCol) {
                if (dy <= W - 2) return r.pillar;
                if (dy == W - 1) return r.light;
            }
            int local = dy - s;
            if (local == 1) {
                if (dx == 0 && dz == -hz + 2) { BlockState c = stackAt(r.dais, 1); if (c != null) return c; }
                if (r.carpet != null && ax <= 1 && dz > -hz + 2) return r.carpet;
                if (ax >= hx - 2 && az < hz - 1 && !(dz > hz - 4)) { BlockState e = r.scatter(r.edgeD, h); if (e != null) return e; }
                if (ax < hx - 3 && ax > 1 && dz > -hz + 6 && dz < hz - 3) { BlockState e = r.scatter(r.floorD, h * 3 + 1); if (e != null) return e; }
            }
            if (dx == 0 && dz == -hz + 2 && local >= 2) { BlockState c = stackAt(r.dais, local); if (c != null) return c; }
            if (dy == W && Math.floorMod(dz + hz, 4) == 2 && (ax == hx - 3 || ax == 0)) { BlockState c = r.scatter(r.ceilD, h * 5 + 2); if (c != null) return c; }
            return AIR;
        }

        @Override public List<BlockPos> chests(Build b, int sd) {
            int hx = hx(b), hz = hz(b);
            List<BlockPos> l = new ArrayList<>();
            for (int i = 0; i < 8; i++) l.add(new BlockPos((i % 2 == 0 ? -1 : 1) * (hx - 1), 1, -hz + 9 + 4 * (i / 2)));
            return l;
        }
        @Override public BlockPos boss(Build b) { return new BlockPos(0, 2, -hz(b) + 4); }
        @Override public BlockPos guardCenter(Build b) { return new BlockPos(0, 1, 2); }
        @Override public int guardRadius(Build b) { return Math.min(hx(b) - 4, 6); }
    }

    // =====================================================================================
    // RECINTO: muro perimetral (con ruina), 4 torreones, patio con atrezzo y casa fuerte central.
    // =====================================================================================
    static final class Courtyard implements Archetype {
        int S(Build b) { return b.radius() == 0 ? 12 : b.radius(); }
        @Override public int halfX(Build b) { return S(b); }
        @Override public int halfZ(Build b) { return S(b); }
        @Override public int height(Build b, int sd) { return 11; }
        @Override public boolean underground() { return false; }

        @Override
        public BlockState block(Resolved r, Build b, int dx, int dy, int dz, int sd) {
            int S = S(b), ax = Math.abs(dx), az = Math.abs(dz);
            if (ax > S || az > S) return null;
            if (dy < 0) return dy >= -10 ? r.foundation : null;
            int h = hash(dx, dy, dz);
            boolean tower = ax >= S - 2 && az >= S - 2;
            boolean outer = Math.max(ax, az) == S;
            boolean house = ax <= 5 && az <= 5;
            if (dy == 0) {
                if (house) return floorPat(r, dx, dz);
                if (ax <= 1 && dz > 5) return r.floorAlt; // camino de la puerta a la casa
                return h % 4 == 0 ? r.floorAlt : r.floor;
            }
            if (tower) {
                if (dy <= 8) return (ax == S - 2 || az == S - 2 || ax == S || az == S) && dy % 4 == 0 ? r.trim : wallVar(r, h);
                if (dy == 9) return (ax == S - 1 && az == S - 1) ? r.light : r.trim;
                return null;
            }
            if (outer) {
                if (dy > 5) return null;
                if (dz == S && ax <= 1 && dy <= 3) return AIR;
                if (dz == S && ax <= 1 && dy == 4) return r.trim;
                if (dz == S && ax == 2 && dy <= 5) return r.pillar;
                if (b.ruin() > 0 && dy >= 2 && Math.floorMod(h, 1000) < b.ruin() * 1000 * (dy >= 3 ? 1.7 : 0.8)) return AIR;
                if (dy == 5) return ((dx + dz) & 1) == 0 ? r.trim : AIR;
                return wallVar(r, h);
            }
            if (house) { // casa fuerte 11x11
                boolean hw = ax == 5 || az == 5;
                if (dy == 7) return r.roof;
                if (dy == 8) return hw && ((dx + dz) & 1) == 0 ? r.wallAlt : null;
                if (dy > 8) return null;
                if (hw) {
                    if (dz == 5 && ax <= 1 && dy <= 3) return AIR;
                    if (dz == 5 && ax <= 1 && dy == 4) return r.trim;
                    boolean winA = ax == 5 && Math.floorMod(dz, 3) == 0 && az < 5;
                    boolean winB = az == 5 && Math.floorMod(dx, 3) == 0 && ax < 5 && !(dz == 5 && ax <= 1);
                    if ((dy == 3 || dy == 4) && (winA || winB)) return r.window;
                    if (dy == 6) return r.trim;
                    if (b.ruin() > 0 && dy >= 4 && Math.floorMod(h, 1000) < b.ruin() * 350) return AIR;
                    return wallVar(r, h);
                }
                if (dx == 0 && dz == -3) { BlockState c = stackAt(r.dais, dy); if (c != null) return c; }
                if (dx == 0 && dz == 1) { BlockState c = stackAt(r.center, dy); if (c != null) return c; }
                if (dy == 1) {
                    if (r.carpet != null && (dx == 0 || dz == 0) && !(dx == 0 && (dz == -3 || dz == 1))) return r.carpet;
                    if (Math.max(ax, az) == 4 && !(dz == 4 && ax <= 2)) { BlockState e = r.scatter(r.edgeD, h); if (e != null) return e; }
                    BlockState f = r.scatter(r.floorD, h * 3 + 1); if (f != null) return f;
                }
                if (dy == 6 && Math.floorMod(dx + dz, 3) == 0) { BlockState c = r.scatter(r.ceilD, h * 5 + 2); if (c != null) return c; }
                return AIR;
            }
            // patio
            if (dy == 1) { BlockState y = r.scatter(r.yardD, h); if (y != null) return y; }
            return dy <= 4 ? AIR : null;
        }

        @Override public List<BlockPos> chests(Build b, int sd) {
            return List.of(new BlockPos(-4, 1, -4), new BlockPos(4, 1, -4), new BlockPos(-4, 1, 3), new BlockPos(4, 1, 3));
        }
        @Override public BlockPos boss(Build b) { return new BlockPos(0, 1, -1); }
        @Override public BlockPos guardCenter(Build b) { return new BlockPos(0, 1, S(b) / 2 + 1); }
        @Override public int guardRadius(Build b) { return Math.max(3, S(b) / 2 - 2); }
    }

    // =====================================================================================
    // CRIPTA: subterránea. Pasillo principal, sala del jefe, 4 celdas laterales y pozo con escalera a la superficie.
    // =====================================================================================
    static final class Crypt implements Archetype {
        record Box(int id, int x0, int x1, int z0, int z1, int h) {}

        static Box[] boxes(int sd) {
            return new Box[]{
                    new Box(1, -7, 7, -18, -5, 7),      // sala del jefe
                    new Box(0, -3, 3, -3, 13, 5),       // pasillo principal
                    new Box(2, -1, 1, -4, -4, 3),       // puerta a la sala del jefe
                    new Box(3, -9, -5, 1, 5, 4), new Box(3, -9, -5, 7, 11, 4),   // celdas izquierda
                    new Box(3, 5, 9, 1, 5, 4), new Box(3, 5, 9, 7, 11, 4),       // celdas derecha
                    new Box(2, -4, -4, 2, 4, 3), new Box(2, -4, -4, 8, 10, 3),   // puertas de celdas
                    new Box(2, 4, 4, 2, 4, 3), new Box(2, 4, 4, 8, 10, 3),
                    new Box(4, -1, 1, 14, 16, sd + 1),  // pozo de acceso
            };
        }

        @Override public int halfX(Build b) { return 11; }
        @Override public int halfZ(Build b) { return 19; }
        @Override public int height(Build b, int sd) { return sd + 4; }
        @Override public boolean underground() { return true; }

        @Override
        public BlockState block(Resolved r, Build b, int dx, int dy, int dz, int sd) {
            Box[] boxes = boxes(sd);
            int h = hash(dx, dy, dz);
            Box inside = null;
            for (Box bx : boxes)
                if (dx >= bx.x0 && dx <= bx.x1 && dz >= bx.z0 && dz <= bx.z1 && dy >= 1 && dy <= bx.h) { inside = bx; break; }
            if (inside != null) return interior(r, inside, dx, dy, dz, h, sd);
            for (Box bx : boxes)
                if (dx >= bx.x0 && dx <= bx.x1 && dz >= bx.z0 && dz <= bx.z1 && dy == 0) return floorPat(r, dx, dz);
            for (Box bx : boxes) {
                if (dx >= bx.x0 - 1 && dx <= bx.x1 + 1 && dz >= bx.z0 - 1 && dz <= bx.z1 + 1 && dy >= 0 && dy <= bx.h + 1) {
                    boolean overInterior = dx >= bx.x0 && dx <= bx.x1 && dz >= bx.z0 && dz <= bx.z1;
                    if (dy == bx.h + 1 && overInterior) { if (bx.id == 4) continue; return r.roof; }
                    if (dy == 0) return r.foundation;
                    return wallVar(r, h);
                }
            }
            return null;
        }

        private BlockState interior(Resolved r, Box bx, int dx, int dy, int dz, int h, int sd) {
            int ax = Math.abs(dx);
            switch (bx.id) {
                case 4: // pozo
                    if (dx == 0 && dz == 16 && dy <= sd + 1) return ladder(Direction.NORTH);
                    return AIR;
                case 2: return AIR;
                case 0: { // pasillo
                    if (dy == 1 && r.carpet != null && dx == 0 && dz <= 12) return r.carpet;
                    boolean doorSide = ax == 3 && ((dz >= 2 && dz <= 4) || (dz >= 8 && dz <= 10));
                    if (dy == 1 && ax == 3 && !doorSide) { BlockState e = r.scatter(r.edgeD, h); if (e != null) return e; }
                    if (dy == 1 && ax <= 2) { BlockState f = r.scatter(r.floorD, h * 3 + 1); if (f != null) return f; }
                    if (ax == 3 && dz % 6 == 0 && dy >= 1 && dy <= 4 && !doorSide) return dy == 4 ? r.light : r.pillar;
                    if (dy == 5 && dx == 0 && Math.floorMod(dz, 4) == 1) { BlockState c = r.scatter(r.ceilD, h * 5 + 2); if (c != null) return c; }
                    return AIR;
                }
                case 1: { // sala del jefe
                    if (dx == 0 && dz == -16) { BlockState c = stackAt(r.dais, dy); if (c != null) return c; }
                    if (ax == 4 && (dz == -8 || dz == -13) && dy <= 5) return dy == 5 ? r.light : r.pillar;
                    if (dy == 1 && r.carpet != null && dx == 0 && dz >= -14) return r.carpet;
                    if (dy == 1 && (ax == 7 || dz == -18)) { BlockState e = r.scatter(r.edgeD, h); if (e != null) return e; }
                    if (dy == 1 && ax <= 5 && dz < -6) { BlockState f = r.scatter(r.floorD, h * 3 + 1); if (f != null) return f; }
                    if (dy == 7 && Math.floorMod(dx + dz, 3) == 0) { BlockState c = r.scatter(r.ceilD, h * 5 + 2); if (c != null) return c; }
                    return AIR;
                }
                default: { // celdas
                    int cz = dz >= 7 ? 9 : 3;
                    if (ax == 7 && dz == cz) { BlockState c = stackAt(r.tomb, dy); if (c != null) return c; }
                    if (dy == 1 && ax == 9) { BlockState e = r.scatter(r.edgeD, h); if (e != null) return e; }
                    if (dy == 4 && ax == 7 && dz == cz) return r.light;
                    return AIR;
                }
            }
        }

        @Override public List<BlockPos> chests(Build b, int sd) {
            return List.of(new BlockPos(-9, 1, 1), new BlockPos(9, 1, 1), new BlockPos(-9, 1, 11), new BlockPos(9, 1, 11),
                    new BlockPos(-6, 1, -17), new BlockPos(6, 1, -17), new BlockPos(-9, 1, 7), new BlockPos(9, 1, 7));
        }
        @Override public BlockPos boss(Build b) { return new BlockPos(0, 1, -12); }
        @Override public BlockPos guardCenter(Build b) { return new BlockPos(0, 1, -9); }
        @Override public int guardRadius(Build b) { return 5; }
    }
}

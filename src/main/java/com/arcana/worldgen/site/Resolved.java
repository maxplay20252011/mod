package com.arcana.worldgen.site;

import com.arcana.content.SiteDefinition.Build;
import com.arcana.content.SiteDefinition.DecorEntry;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.slf4j.Logger;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Plano con los bloques ya resueltos (una vez por llamada, no por bloque). */
public final class Resolved {
    private static final Logger LOGGER = LogUtils.getLogger();

    public record Entry(BlockState state, int weight) {}

    public final BlockState wall, wallAlt, wallCrack, floor, floorAlt, pillar, roof, trim, light, window, foundation;
    public final BlockState carpet; // puede ser null
    public final List<Entry> floorD, edgeD, ceilD, yardD;
    public final List<BlockState> center, dais, tomb;
    public final int density;
    public final double ruin;

    private Resolved(Build b) {
        Map<String, String> p = b.palette();
        wall = block(p, "wall", "minecraft:stone_bricks", null);
        wallAlt = block(p, "wall_alt", null, wall);
        wallCrack = block(p, "wall_crack", null, wall);
        floor = block(p, "floor", null, wall);
        floorAlt = block(p, "floor_alt", null, floor);
        pillar = block(p, "pillar", null, wall);
        roof = block(p, "roof", null, wall);
        trim = block(p, "trim", null, wallAlt);
        light = block(p, "light", "minecraft:glowstone", null);
        window = block(p, "window", "minecraft:glass", null);
        foundation = block(p, "foundation", null, wall);
        carpet = p.containsKey("carpet") ? state(p.get("carpet"), Map.of()) : null;
        floorD = entries(b.decor().floor()); edgeD = entries(b.decor().edge());
        ceilD = entries(b.decor().ceiling()); yardD = entries(b.decor().yard());
        center = stack(b.decor().centerpiece()); dais = stack(b.decor().dais()); tomb = stack(b.decor().tomb());
        density = b.density();
        ruin = b.ruin();
    }

    public static Resolved of(Build b) { return new Resolved(b); }

    private static BlockState block(Map<String, String> p, String key, String def, BlockState fallback) {
        if (p.containsKey(key)) return state(p.get(key), Map.of());
        return def != null ? state(def, Map.of()) : fallback;
    }

    private static List<BlockState> stack(List<String> ids) {
        List<BlockState> l = new ArrayList<>();
        for (String id : ids) l.add(state(id, Map.of()));
        return l;
    }

    private static List<Entry> entries(List<DecorEntry> src) {
        List<Entry> l = new ArrayList<>();
        for (DecorEntry e : src) l.add(new Entry(state(e.block(), e.props()), Math.max(1, e.weight())));
        return l;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static BlockState state(String id, Map<String, String> props) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        Optional<net.minecraft.world.level.block.Block> b = rl == null ? Optional.empty() : BuiltInRegistries.BLOCK.getOptional(rl);
        if (b.isEmpty()) { LOGGER.error("Bloque desconocido en plano: {}", id); return Blocks.STONE_BRICKS.defaultBlockState(); }
        BlockState s = b.get().defaultBlockState();
        for (var e : props.entrySet()) {
            Property p = s.getBlock().getStateDefinition().getProperty(e.getKey());
            if (p == null) { LOGGER.error("Propiedad {} no existe en {}", e.getKey(), id); continue; }
            Optional v = p.getValue(e.getValue());
            if (v.isPresent()) s = s.setValue(p, (Comparable) v.get());
        }
        return s;
    }

    /** Elige una entrada ponderada con probabilidad density/1000; null si no toca colocar nada. */
    public BlockState scatter(List<Entry> l, int hash) {
        if (l.isEmpty() || Math.floorMod(hash, 1000) >= density) return null;
        return pick(l, hash / 1000);
    }

    public BlockState pick(List<Entry> l, int hash) {
        if (l.isEmpty()) return null;
        int total = 0;
        for (Entry e : l) total += e.weight();
        int x = Math.floorMod(hash * 31 + 7, total);
        for (Entry e : l) { x -= e.weight(); if (x < 0) return e.state(); }
        return l.get(0).state();
    }
}

package com.arcana.worldgen;

import net.minecraft.core.BlockPos;

/**
 * Contexto de colocación manual (comando / ítem de creativo). Mientras está activo, las estructuras deben usar
 * {@link #origin()} como punto de anclaje en vez de buscar suelo/bioma ellas mismas. Contrato para las 100 estructuras.
 */
public final class ManualPlacement {
    private static final ThreadLocal<BlockPos> ORIGIN = new ThreadLocal<>();
    private ManualPlacement() {}

    public static boolean active() { return ORIGIN.get() != null; }
    /** Punto de anclaje: X/Z exactos y Y = primer bloque libre sobre el suelo. */
    public static BlockPos origin() { return ORIGIN.get(); }
    static void set(BlockPos p) { ORIGIN.set(p); }
    static void clear() { ORIGIN.remove(); }
}

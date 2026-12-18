package com.arcana.worldgen.site;

import com.arcana.content.SiteDefinition.Build;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;

/** Geometría de un tipo de edificio. Todas las coordenadas son relativas al centro; dy=0 es el suelo. */
public interface Archetype {
    int halfX(Build b);
    int halfZ(Build b);
    /** Altura máxima sobre el suelo que ocupa la estructura. sd = distancia suelo→superficie (solo subterráneas). */
    int height(Build b, int sd);
    boolean underground();
    /** null = no tocar el bloque. */
    BlockState block(Resolved r, Build b, int dx, int dy, int dz, int sd);
    /** Posibles posiciones de cofres, en orden de prioridad. */
    List<BlockPos> chests(Build b, int sd);
    BlockPos boss(Build b);
    BlockPos guardCenter(Build b);
    int guardRadius(Build b);
}

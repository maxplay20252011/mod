package com.arcana.content;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** Carga y valida los JSON de estructuras al (re)cargar datapacks. Un JSON roto no tumba al resto. */
public class SiteManager extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().create();
    public static final SiteManager INSTANCE = new SiteManager(); // debe ir después de GSON
    private volatile Map<ResourceLocation, SiteDefinition> sites = Collections.emptyMap();

    private SiteManager() { super(GSON, "arcana/sites"); }

    public Map<ResourceLocation, SiteDefinition> all() { return sites; }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager rm, ProfilerFiller profiler) {
        Map<ResourceLocation, SiteDefinition> out = new HashMap<>();
        files.forEach((id, json) -> SiteDefinition.CODEC.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(err -> LOGGER.error("Site {} inválido: {}", id, err))
                .ifPresent(def -> out.put(id, def)));
        sites = Map.copyOf(out);
        LOGGER.info("Arcana: {} estructuras cargadas", sites.size());
    }
}

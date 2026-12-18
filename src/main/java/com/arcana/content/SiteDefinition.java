package com.arcana.content;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Definición data-driven de una estructura: bioma, jefes (con comportamiento por datos), defensores, loot y,
 * opcionalmente, el plano de construcción ({@link Build}) que usa el motor genérico de estructuras.
 */
public record SiteDefinition(
        String theme,
        ResourceLocation biomeTag,
        ResourceLocation dimension,
        int tier,
        List<Boss> bosses,
        List<Guard> guards,
        ResourceLocation lootTable,
        Optional<Build> build) {

    private static final Codec<Map<String, String>> STR_MAP = Codec.unboundedMap(Codec.STRING, Codec.STRING);

    // ---------- jefes ----------
    /** Habilidad de jefe. type: slam | aura | lightning | teleport | pull | fire | summon. */
    public record Ability(String type, int interval, double radius, double amount, Optional<ResourceLocation> effect,
                          Optional<ResourceLocation> entity, int count, double threshold) {
        public static final Codec<Ability> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("type").forGetter(Ability::type),
                Codec.INT.optionalFieldOf("interval", 100).forGetter(Ability::interval),
                Codec.DOUBLE.optionalFieldOf("radius", 6.0).forGetter(Ability::radius),
                Codec.DOUBLE.optionalFieldOf("amount", 6.0).forGetter(Ability::amount),
                ResourceLocation.CODEC.optionalFieldOf("effect").forGetter(Ability::effect),
                ResourceLocation.CODEC.optionalFieldOf("entity").forGetter(Ability::entity),
                Codec.INT.optionalFieldOf("count", 2).forGetter(Ability::count),
                Codec.DOUBLE.optionalFieldOf("threshold", 0.0).forGetter(Ability::threshold)).apply(i, Ability::new));
    }

    /** Personalización de un jefe sobre un mob vanilla: nombre, stats, equipo, barra de vida, habilidades y loot. */
    public record BossSpec(String name, double health, double damage, double armor, String color,
                           Map<String, ResourceLocation> equipment, List<Ability> abilities,
                           Optional<ResourceLocation> lootTable, int xp) {
        public static final Codec<BossSpec> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("name").forGetter(BossSpec::name),
                Codec.DOUBLE.optionalFieldOf("health", 100.0).forGetter(BossSpec::health),
                Codec.DOUBLE.optionalFieldOf("damage", 8.0).forGetter(BossSpec::damage),
                Codec.DOUBLE.optionalFieldOf("armor", 4.0).forGetter(BossSpec::armor),
                Codec.STRING.optionalFieldOf("color", "red").forGetter(BossSpec::color),
                Codec.unboundedMap(Codec.STRING, ResourceLocation.CODEC).optionalFieldOf("equipment", Map.of()).forGetter(BossSpec::equipment),
                Ability.CODEC.listOf().optionalFieldOf("abilities", List.of()).forGetter(BossSpec::abilities),
                ResourceLocation.CODEC.optionalFieldOf("loot_table").forGetter(BossSpec::lootTable),
                Codec.INT.optionalFieldOf("xp", 50).forGetter(BossSpec::xp)).apply(i, BossSpec::new));
    }

    public record Boss(ResourceLocation entity, int count, Optional<BossSpec> spec) {
        public static final Codec<Boss> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("entity").forGetter(Boss::entity),
                Codec.INT.optionalFieldOf("count", 1).forGetter(Boss::count),
                BossSpec.CODEC.optionalFieldOf("boss").forGetter(Boss::spec)).apply(i, Boss::new));
    }

    public record Guard(ResourceLocation entity, int min, int max) {
        public static final Codec<Guard> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("entity").forGetter(Guard::entity),
                Codec.INT.fieldOf("min").forGetter(Guard::min),
                Codec.INT.fieldOf("max").forGetter(Guard::max)).apply(i, Guard::new));
    }

    // ---------- construcción ----------
    public record DecorEntry(String block, int weight, Map<String, String> props) {
        public static final Codec<DecorEntry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("block").forGetter(DecorEntry::block),
                Codec.INT.optionalFieldOf("weight", 1).forGetter(DecorEntry::weight),
                STR_MAP.optionalFieldOf("props", Map.of()).forGetter(DecorEntry::props)).apply(i, DecorEntry::new));
    }

    /** Listas de atrezzo por zona + pilas de bloques para piezas centrales. */
    public record Decor(List<DecorEntry> floor, List<DecorEntry> edge, List<DecorEntry> ceiling, List<DecorEntry> yard,
                        List<String> centerpiece, List<String> dais, List<String> tomb) {
        public static final Decor EMPTY = new Decor(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        public static final Codec<Decor> CODEC = RecordCodecBuilder.create(i -> i.group(
                DecorEntry.CODEC.listOf().optionalFieldOf("floor", List.of()).forGetter(Decor::floor),
                DecorEntry.CODEC.listOf().optionalFieldOf("edge", List.of()).forGetter(Decor::edge),
                DecorEntry.CODEC.listOf().optionalFieldOf("ceiling", List.of()).forGetter(Decor::ceiling),
                DecorEntry.CODEC.listOf().optionalFieldOf("yard", List.of()).forGetter(Decor::yard),
                Codec.STRING.listOf().optionalFieldOf("centerpiece", List.of()).forGetter(Decor::centerpiece),
                Codec.STRING.listOf().optionalFieldOf("dais", List.of()).forGetter(Decor::dais),
                Codec.STRING.listOf().optionalFieldOf("tomb", List.of()).forGetter(Decor::tomb)).apply(i, Decor::new));
    }

    /** archetype: tower | hall | crypt | courtyard. Las dimensiones a 0 usan el valor por defecto del arquetipo. */
    public record Build(String archetype, int radius, int floors, int depth, int halfX, int halfZ, double ruin,
                        int chests, int density, Map<String, String> palette, Decor decor) {
        public static final Codec<Build> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("archetype").forGetter(Build::archetype),
                Codec.INT.optionalFieldOf("radius", 0).forGetter(Build::radius),
                Codec.INT.optionalFieldOf("floors", 3).forGetter(Build::floors),
                Codec.INT.optionalFieldOf("depth", 14).forGetter(Build::depth),
                Codec.INT.optionalFieldOf("half_x", 0).forGetter(Build::halfX),
                Codec.INT.optionalFieldOf("half_z", 0).forGetter(Build::halfZ),
                Codec.DOUBLE.optionalFieldOf("ruin", 0.0).forGetter(Build::ruin),
                Codec.INT.optionalFieldOf("chests", 3).forGetter(Build::chests),
                Codec.INT.optionalFieldOf("density", 70).forGetter(Build::density),
                STR_MAP.optionalFieldOf("palette", Map.of()).forGetter(Build::palette),
                Decor.CODEC.optionalFieldOf("decor", Decor.EMPTY).forGetter(Build::decor)).apply(i, Build::new));
    }

    public static final Codec<SiteDefinition> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("theme").forGetter(SiteDefinition::theme),
            ResourceLocation.CODEC.fieldOf("biome_tag").forGetter(SiteDefinition::biomeTag),
            ResourceLocation.CODEC.optionalFieldOf("dimension", new ResourceLocation("minecraft:overworld")).forGetter(SiteDefinition::dimension),
            Codec.intRange(1, 5).fieldOf("tier").forGetter(SiteDefinition::tier),
            Boss.CODEC.listOf().fieldOf("bosses").forGetter(SiteDefinition::bosses),
            Guard.CODEC.listOf().optionalFieldOf("guards", List.of()).forGetter(SiteDefinition::guards),
            ResourceLocation.CODEC.fieldOf("loot_table").forGetter(SiteDefinition::lootTable),
            Build.CODEC.optionalFieldOf("build").forGetter(SiteDefinition::build)).apply(i, SiteDefinition::new));
}

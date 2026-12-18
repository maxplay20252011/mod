package com.arcana.content;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import java.util.List;

/**
 * Definición data-driven de una de las 100 estructuras. Cada JSON en data/arcana/arcana/sites/
 * describe bioma, jefe(s), defensores y loot, sin escribir código por estructura.
 */
public record SiteDefinition(
        String theme,
        ResourceLocation biomeTag,
        ResourceLocation dimension,
        int tier,
        List<Boss> bosses,
        List<Guard> guards,
        ResourceLocation lootTable) {

    public record Boss(ResourceLocation entity, int count) {
        public static final Codec<Boss> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("entity").forGetter(Boss::entity),
                Codec.INT.optionalFieldOf("count", 1).forGetter(Boss::count)).apply(i, Boss::new));
    }

    public record Guard(ResourceLocation entity, int min, int max) {
        public static final Codec<Guard> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("entity").forGetter(Guard::entity),
                Codec.INT.fieldOf("min").forGetter(Guard::min),
                Codec.INT.fieldOf("max").forGetter(Guard::max)).apply(i, Guard::new));
    }

    public static final Codec<SiteDefinition> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("theme").forGetter(SiteDefinition::theme),
            ResourceLocation.CODEC.fieldOf("biome_tag").forGetter(SiteDefinition::biomeTag),
            ResourceLocation.CODEC.optionalFieldOf("dimension", new ResourceLocation("minecraft:overworld")).forGetter(SiteDefinition::dimension),
            Codec.intRange(1, 5).fieldOf("tier").forGetter(SiteDefinition::tier),
            Boss.CODEC.listOf().fieldOf("bosses").forGetter(SiteDefinition::bosses),
            Guard.CODEC.listOf().optionalFieldOf("guards", List.of()).forGetter(SiteDefinition::guards),
            ResourceLocation.CODEC.fieldOf("loot_table").forGetter(SiteDefinition::lootTable)).apply(i, SiteDefinition::new));
}

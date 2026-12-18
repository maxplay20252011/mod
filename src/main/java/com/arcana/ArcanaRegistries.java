package com.arcana;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Punto único de registro. Las tandas de contenido añaden aquí sus DeferredRegister. */
public final class ArcanaRegistries {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Arcana.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Arcana.MOD_ID);

    public static final RegistryObject<Item> ARCANE_SHARD = ITEMS.register("arcane_shard", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> ARCANE_STAFF = ITEMS.register("arcane_staff", () -> new com.arcana.magic.StaffItem(new Item.Properties()));

    public static final RegistryObject<Item> STRUCTURE_PLACER = ITEMS.register("structure_placer", () -> new com.arcana.content.PlacerItem(new Item.Properties().rarity(net.minecraft.world.item.Rarity.EPIC)));

    public static final RegistryObject<CreativeModeTab> MAIN_TAB = TABS.register("main", () ->
            CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.arcana"))
                    .icon(() -> ARCANE_SHARD.get().getDefaultInstance())
                    .displayItems((p, out) -> ITEMS.getEntries().forEach(e -> out.accept(e.get())))
                    .build());

    private ArcanaRegistries() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        TABS.register(bus);
        com.arcana.magic.ArcanaSpells.register(bus);
        com.arcana.entity.ArcanaEntities.register(bus);
        com.arcana.portal.ArcanaBlocks.register(bus);
        com.arcana.worldgen.SunkenObservatory.Registry.register(bus);
        com.arcana.worldgen.site.SiteStructure.Registry.register(bus);
    }
}

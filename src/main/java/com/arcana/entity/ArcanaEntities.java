package com.arcana.entity;

import com.arcana.Arcana;
import net.minecraft.client.renderer.entity.DrownedRenderer;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ArcanaEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Arcana.MOD_ID);

    public static final RegistryObject<EntityType<DrownedAstronomer>> DROWNED_ASTRONOMER = ENTITIES.register("drowned_astronomer",
            () -> EntityType.Builder.of(DrownedAstronomer::new, MobCategory.MONSTER)
                    .sized(0.7f, 2.1f).clientTrackingRange(10).build("drowned_astronomer"));

    private ArcanaEntities() {}

    public static void register(IEventBus bus) { ENTITIES.register(bus); }

    @Mod.EventBusSubscriber(modid = Arcana.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        @SubscribeEvent
        public static void attributes(EntityAttributeCreationEvent e) {
            e.put(DROWNED_ASTRONOMER.get(), DrownedAstronomer.createAttributes().build());
        }
    }

    @Mod.EventBusSubscriber(modid = Arcana.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ClientEvents {
        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerEntityRenderer(DROWNED_ASTRONOMER.get(), DrownedRenderer::new);
        }
    }
}

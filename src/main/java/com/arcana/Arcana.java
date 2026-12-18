package com.arcana;

import com.arcana.content.SiteManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Arcana.MOD_ID)
public class Arcana {
    public static final String MOD_ID = "arcana";

    public Arcana() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ArcanaRegistries.register(modBus);
        MinecraftForge.EVENT_BUS.addListener((AddReloadListenerEvent e) -> e.addListener(SiteManager.INSTANCE));
    }
}

package com.arcana.magic;

import com.arcana.Arcana;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;

public final class ManaCapability {
    public static final Capability<ManaData> MANA = CapabilityManager.get(new CapabilityToken<>() {});
    private static final ResourceLocation KEY = new ResourceLocation(Arcana.MOD_ID, "mana");

    private ManaCapability() {}

    public static LazyOptional<ManaData> of(Player p) { return p.getCapability(MANA); }

    private static class Provider implements ICapabilitySerializable<CompoundTag> {
        private final ManaData data = new ManaData();
        private final LazyOptional<ManaData> opt = LazyOptional.of(() -> data);
        @Override public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, Direction side) {
            return MANA.orEmpty(cap, opt);
        }
        @Override public CompoundTag serializeNBT() { return data.serializeNBT(); }
        @Override public void deserializeNBT(CompoundTag t) { data.deserializeNBT(t); }
    }

    @Mod.EventBusSubscriber(modid = Arcana.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        @SubscribeEvent
        public static void register(RegisterCapabilitiesEvent e) { e.register(ManaData.class); }
    }

    @Mod.EventBusSubscriber(modid = Arcana.MOD_ID)
    public static final class ForgeEvents {
        @SubscribeEvent
        public static void attach(AttachCapabilitiesEvent<net.minecraft.world.entity.Entity> e) {
            if (e.getObject() instanceof Player) e.addCapability(KEY, new Provider());
        }

        @SubscribeEvent
        public static void clone(PlayerEvent.Clone e) {
            e.getOriginal().reviveCaps();
            of(e.getOriginal()).ifPresent(old -> of(e.getEntity()).ifPresent(n -> n.copyFrom(old)));
            e.getOriginal().invalidateCaps();
        }

        @SubscribeEvent
        public static void tick(TickEvent.PlayerTickEvent e) {
            if (e.phase == TickEvent.Phase.END && !e.player.level().isClientSide) of(e.player).ifPresent(ManaData::regen);
        }
    }
}

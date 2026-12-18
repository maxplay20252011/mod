package com.arcana.magic;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import java.util.ArrayList;
import java.util.List;

/** Bastón: clic derecho lanza el hechizo seleccionado; agachado + clic derecho cambia de hechizo. */
public class StaffItem extends Item {
    private static final String TAG = "spell";

    public StaffItem(Properties props) { super(props.stacksTo(1)); }

    private static List<ResourceLocation> ids() {
        List<ResourceLocation> l = new ArrayList<>(ArcanaSpells.REGISTRY.get().getKeys());
        l.sort(ResourceLocation::compareTo);
        return l;
    }

    public static ResourceLocation selected(ItemStack s) {
        List<ResourceLocation> l = ids();
        ResourceLocation cur = ResourceLocation.tryParse(s.getOrCreateTag().getString(TAG));
        return cur != null && l.contains(cur) ? cur : l.get(0);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        if (p.isShiftKeyDown()) {
            List<ResourceLocation> l = ids();
            ResourceLocation next = l.get((l.indexOf(selected(stack)) + 1) % l.size());
            stack.getOrCreateTag().putString(TAG, next.toString());
            if (!level.isClientSide) p.displayClientMessage(Component.translatable("message.arcana.spell_selected",
                    Component.translatable("spell." + next.getNamespace() + "." + next.getPath())), true);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        Spell spell = ArcanaSpells.REGISTRY.get().getValue(selected(stack));
        if (spell != null && !p.getCooldowns().isOnCooldown(this) && spell.tryCast(level, p)) {
            p.getCooldowns().addCooldown(this, spell.cooldownTicks());
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return InteractionResultHolder.fail(stack);
    }
}

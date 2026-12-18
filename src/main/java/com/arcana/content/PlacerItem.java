package com.arcana.content;

import com.arcana.worldgen.StructurePlacer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import java.util.ArrayList;
import java.util.List;

/** Solo creativo. Agachado + clic derecho: cambia de estructura. Clic derecho en un bloque: la coloca encima. */
public class PlacerItem extends Item {
    private static final String TAG = "site";

    public PlacerItem(Properties props) { super(props.stacksTo(1)); }

    private static List<ResourceLocation> ids() {
        List<ResourceLocation> l = new ArrayList<>(SiteManager.INSTANCE.all().keySet());
        l.sort(ResourceLocation::compareTo);
        return l;
    }

    private static ResourceLocation selected(ItemStack s, List<ResourceLocation> l) {
        ResourceLocation cur = ResourceLocation.tryParse(s.getOrCreateTag().getString(TAG));
        return cur != null && l.contains(cur) ? cur : l.get(0);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        if (!p.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
        if (!level.isClientSide) { // la lista de estructuras solo existe en el servidor
            List<ResourceLocation> l = ids();
            if (l.isEmpty()) return InteractionResultHolder.fail(stack);
            ResourceLocation next = l.get((l.indexOf(selected(stack, l)) + 1) % l.size());
            stack.getOrCreateTag().putString(TAG, next.toString());
            p.displayClientMessage(Component.translatable("message.arcana.site_selected", next.toString()), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        Player p = c.getPlayer();
        if (p == null || p.isShiftKeyDown()) return InteractionResult.PASS;
        if (c.getLevel().isClientSide) return InteractionResult.SUCCESS;
        if (!p.isCreative()) {
            p.displayClientMessage(Component.translatable("message.arcana.creative_only"), true);
            return InteractionResult.FAIL;
        }
        List<ResourceLocation> l = ids();
        if (l.isEmpty()) return InteractionResult.FAIL;
        ResourceLocation id = selected(c.getItemInHand(), l);
        Component err = StructurePlacer.place((ServerLevel) c.getLevel(), id, c.getClickedPos().above());
        p.displayClientMessage(err != null ? err : Component.translatable("message.arcana.placed_short", id.toString()), true);
        return err == null ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }
}

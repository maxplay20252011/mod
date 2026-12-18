package com.arcana.content;

import com.arcana.Arcana;
import com.arcana.worldgen.StructurePlacer;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** /arcana place <estructura> [x y z]: sin coordenadas usa el bloque al que miras. */
@Mod.EventBusSubscriber(modid = Arcana.MOD_ID)
public final class ArcanaCommands {
    private ArcanaCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent e) {
        CommandDispatcher<CommandSourceStack> d = e.getDispatcher();
        d.register(Commands.literal("arcana").requires(s -> s.hasPermission(2))
                .then(Commands.literal("place")
                        .then(Commands.argument("site", ResourceLocationArgument.id())
                                .suggests((c, b) -> SharedSuggestionProvider.suggestResource(SiteManager.INSTANCE.all().keySet(), b))
                                .executes(c -> place(c, null))
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(c -> place(c, BlockPosArgument.getBlockPos(c, "pos"))))))
                .then(Commands.literal("slice")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .then(Commands.argument("half", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 30)).executes(c -> {
                                    BlockPos p = BlockPosArgument.getBlockPos(c, "pos");
                                    int half = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "half");
                                    StringBuilder sb = new StringBuilder("\n");
                                    var level = c.getSource().getLevel();
                                    for (int z = -half; z <= half; z++) {
                                        for (int x = -half; x <= half; x++) {
                                            var st = level.getBlockState(p.offset(x, 0, z));
                                            String path = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath();
                                            char ch = st.isAir() ? '.' : path.equals("ladder") ? 'H' : path.equals("chest") ? 'C' : path.contains("glass") ? '=' : path.equals("water") ? '~' : Character.toLowerCase(path.charAt(0));
                                            sb.append(ch);
                                        }
                                        sb.append('\n');
                                    }
                                    c.getSource().sendSuccess(() -> Component.literal(sb.toString()), false);
                                    return 1;
                                }))))
                .then(Commands.literal("portal")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos()).executes(c -> {
                            BlockPos p = BlockPosArgument.getBlockPos(c, "pos");
                            com.arcana.portal.ArcanePortals.build(c.getSource().getLevel(), p);
                            c.getSource().sendSuccess(() -> Component.translatable("message.arcana.portal_built", p.getX(), p.getY(), p.getZ()), true);
                            return 1;
                        }))));
    }

    private static int place(CommandContext<CommandSourceStack> c, BlockPos explicit) {
        CommandSourceStack src = c.getSource();
        ResourceLocation id = ResourceLocationArgument.getId(c, "site");
        BlockPos pos = explicit;
        if (pos == null) {
            if (!(src.getEntity() instanceof Player p)) {
                src.sendFailure(Component.translatable("message.arcana.need_pos"));
                return 0;
            }
            HitResult hit = p.pick(100, 0, false);
            pos = hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK ? b.getBlockPos().above() : p.blockPosition();
        }
        Component err = StructurePlacer.place(src.getLevel(), id, pos);
        if (err != null) { src.sendFailure(err); return 0; }
        BlockPos shown = pos;
        src.sendSuccess(() -> Component.translatable("message.arcana.placed", id.toString(), shown.getX(), shown.getY(), shown.getZ()), true);
        return 1;
    }
}

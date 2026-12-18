package com.arcana.portal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ArcanePortalBlock extends Block {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final VoxelShape SHAPE_X = Block.box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape SHAPE_Z = Block.box(6, 0, 0, 10, 16, 16);

    public ArcanePortalBlock() {
        super(BlockBehaviour.Properties.of().noCollission().strength(-1f).noLootTable().lightLevel(s -> 11).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(AXIS); }

    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return s.getValue(AXIS) == Direction.Axis.X ? SHAPE_X : SHAPE_Z;
    }

    @Override public ItemStack getCloneItemStack(BlockGetter l, BlockPos p, BlockState s) { return ItemStack.EMPTY; }

    /** Si falta marco o portal en el plano del portal, se desvanece. */
    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos npos) {
        Direction.Axis a = state.getValue(AXIS);
        if (dir.getAxis() == Direction.Axis.Y || dir.getAxis() == a) {
            boolean ok = neighbor.is(ArcanaBlocks.ARCANE_FRAME.get()) || (neighbor.is(this) && neighbor.getValue(AXIS) == a);
            if (!ok) return Blocks.AIR.defaultBlockState();
        }
        return state;
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity e) {
        if (!(level instanceof ServerLevel sl) || e.isPassenger() || e.isVehicle() || !e.canChangeDimensions()) return;
        if (e.isOnPortalCooldown()) { e.setPortalCooldown(e.getDimensionChangingDelay()); return; } // hay que salir del portal para reactivarlo
        ArcanePortals.travel(e, sl, pos);
    }
}

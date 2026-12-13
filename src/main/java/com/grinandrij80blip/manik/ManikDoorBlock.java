package com.grinandrij80blip.manik;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.redstone.Orientation;

/**
 * A two block high MANIK door. Looks and swings like a vanilla door, but hands and redstone do nothing:
 * it opens only when {@link #shouldOpen} says so.
 */
public abstract class ManikDoorBlock extends DoorBlock {
    protected ManikDoorBlock(Properties properties) {
        super(BlockSetType.IRON, properties);
    }

    protected abstract boolean shouldOpen(ServerLevel level);

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide() && !state.is(oldState.getBlock())) {
            level.scheduleTick(pos, this, 5);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(HALF) != DoubleBlockHalf.LOWER) return;
        BlockPos above = pos.above();
        BlockState top = level.getBlockState(above);
        if (!top.is(this) || top.getValue(HALF) != DoubleBlockHalf.UPPER) {
            // Doors placed before they became two blocks high get their upper half here.
            BlockState below = level.getBlockState(pos.below());
            boolean topOfOldStack = below.is(this) && below.getValue(HALF) == DoubleBlockHalf.LOWER;
            if (!topOfOldStack && (top.is(this) || top.canBeReplaced())) {
                level.setBlock(above, state.setValue(HALF, DoubleBlockHalf.UPPER),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        boolean open = shouldOpen(level);
        if (state.getValue(OPEN) != open) {
            level.setBlock(pos, state.setValue(OPEN, open), Block.UPDATE_CLIENTS);
        }
        level.scheduleTick(pos, this, 5);
    }

    /** Redstone does not move MANIK doors. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                   Orientation orientation, boolean movedByPiston) {
    }

    /** Unlike vanilla doors they need no floor under them. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER || level.getBlockState(pos.below()).is(this);
    }
}

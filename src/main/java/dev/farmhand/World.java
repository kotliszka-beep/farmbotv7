package dev.farmhand;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Questions about blocks. */
final class World {
    static BlockState state(BlockPos p) {
        return Minecraft.getInstance().level.getBlockState(p);
    }

    static boolean climbable(BlockPos p) {
        BlockState s = state(p);
        return Config.data.ladders && s.is(BlockTags.CLIMBABLE) && !s.is(Blocks.SCAFFOLDING);
    }

    static boolean passable(BlockPos p) {
        BlockState s = state(p);
        if (climbable(p) && s.getFluidState().isEmpty()) return true;
        return s.getCollisionShape(Minecraft.getInstance().level, p).isEmpty() && s.getFluidState().isEmpty()
                && !s.is(Blocks.FIRE) && !s.is(Blocks.COBWEB) && !s.is(Blocks.SWEET_BERRY_BUSH);
    }

    static boolean floor(BlockPos p) {
        var shape = state(p).getCollisionShape(Minecraft.getInstance().level, p);
        return !shape.isEmpty() && shape.max(Direction.Axis.Y) <= 1.0 && !state(p).is(Blocks.MAGMA_BLOCK);
    }

    static boolean touchesLiquid(BlockPos p) {
        for (Direction d : Direction.values()) {
            if (!state(p.relative(d)).getFluidState().isEmpty()) return true;
        }
        return false;
    }

    /** Never chests, furnaces, bedrock or liquids. */
    static boolean breakable(BlockPos p) {
        BlockState s = state(p);
        if (s.isAir() || s.is(BlockTags.CLIMBABLE) || !s.getFluidState().isEmpty() || s.hasBlockEntity()) return false;
        if (s.getDestroySpeed(Minecraft.getInstance().level, p) < 0) return false;
        return !Config.data.avoidLiquids || !touchesLiquid(p);
    }

    static Vec3 aim(BlockPos p) {
        var shape = state(p).getShape(Minecraft.getInstance().level, p);
        if (shape.isEmpty()) return Vec3.atCenterOf(p);
        return shape.bounds().getCenter().add(p.getX(), p.getY(), p.getZ());
    }

    /** The first block hit when looking from eye towards p. */
    static BlockPos sight(Vec3 eye, BlockPos p) {
        var mc = Minecraft.getInstance();
        return mc.level.clip(new ClipContext(eye, aim(p), ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE, mc.player)).getBlockPos();
    }
}

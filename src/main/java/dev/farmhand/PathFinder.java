package dev.farmhand;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.*;
import java.util.function.Predicate;

/** A* over places the player can stand. Can dig through blocks and pillar up. */
final class PathFinder {
    private record Node(BlockPos pos, Node parent, double cost, double score) {}

    static List<BlockPos> find(BlockPos start, BlockPos aim, Predicate<BlockPos> goal,
                               boolean dig, boolean pillar) {
        return find(start, aim, goal, dig, pillar, false);
    }

    /** With partial, returns the way to the closest point found when the goal is too far. */
    static List<BlockPos> find(BlockPos start, BlockPos aim, Predicate<BlockPos> goal,
                               boolean dig, boolean pillar, boolean partial) {
        Node closest = null;
        double closestDist = Math.sqrt(start.distSqr(aim)) - 4;
        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(Node::score));
        Map<BlockPos, Double> best = new HashMap<>();
        open.add(new Node(start, null, 0, 0));
        best.put(start, 0.0);
        int visited = 0;
        while (!open.isEmpty() && visited++ < 15000) {
            Node n = open.poll();
            if (goal.test(n.pos)) return trace(n);
            double left = Math.sqrt(n.pos.distSqr(aim));
            if (left < closestDist) {
                closest = n;
                closestDist = left;
            }
            BlockPos p = n.pos;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos side = p.relative(d);
                // flat
                step(n, side, 1, dig, open, best, aim, World.floor(side.below()) || World.climbable(side), side, side.above());
                // up one
                BlockPos up = side.above();
                step(n, up, 2, dig, open, best, aim, World.floor(side), p.above(2), up, up.above());
                // down one to three
                for (int drop = 1; drop <= 3; drop++) {
                    BlockPos low = side.below(drop);
                    if (!World.floor(low.below())) continue;
                    boolean clear = true;
                    for (int i = 0; i < drop - 1; i++) clear &= World.passable(side.below(i));
                    if (clear) step(n, low, 1 + drop, dig, open, best, aim, true, side.above(), side, low);
                    break;
                }
            }
            // diagonals: never dig, and both corners must be open
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos c1 = p.relative(d), c2 = p.relative(d.getClockWise());
                BlockPos diag = c1.relative(d.getClockWise());
                step(n, diag, 1.41, false, open, best, aim, World.floor(diag.below()),
                        diag, diag.above(), c1, c1.above(), c2, c2.above());
                BlockPos high = diag.above();
                step(n, high, 2.4, false, open, best, aim, World.floor(diag), p.above(2), high, high.above(),
                        c1.above(), c1.above(2), c2.above(), c2.above(2));
            }
            // ladders and vines
            if (World.climbable(p) || World.climbable(p.above())) {
                step(n, p.above(), 1.5, dig, open, best, aim, true, p.above(), p.above(2));
            }
            if (World.climbable(p.below())) {
                step(n, p.below(), 1.5, dig, open, best, aim, true, p.below());
            }
            // straight down
            BlockPos below = p.below();
            step(n, below, 3, dig, open, best, aim, World.floor(below.below()), below);
            // pillar up
            if (pillar) step(n, p.above(), 6, dig, open, best, aim, true, p.above(2));
        }
        return partial && closest != null ? trace(closest) : null;
    }

    private static List<BlockPos> trace(Node n) {
        LinkedList<BlockPos> path = new LinkedList<>();
        for (Node c = n; c.parent != null; c = c.parent) path.addFirst(c.pos);
        return path;
    }

    private static void step(Node from, BlockPos to, double cost, boolean dig, PriorityQueue<Node> open,
                             Map<BlockPos, Double> best, BlockPos aim, boolean supported, BlockPos... space) {
        if (!supported) return;
        for (BlockPos s : space) {
            if (World.passable(s)) continue;
            if (!dig || !World.breakable(s)) return;
            cost += 4;
        }
        double total = from.cost + cost;
        if (total >= best.getOrDefault(to, Double.MAX_VALUE)) return;
        best.put(to, total);
        double h = Math.max(0, Math.sqrt(to.distSqr(aim)) - 3);
        open.add(new Node(to, from, total, total + h));
    }
}

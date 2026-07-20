package com.arenaapi.util;

import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;

import java.util.ArrayList;
import java.util.List;

/**
 * Captures the block state of a Cuboid so it can be restored later.
 * <p>
 * This is a simple in-memory snapshot — it stores every block's BlockData
 * within the region. That's plenty fast for typical arena sizes (a few
 * thousand blocks) but for very large maps you may want to swap this out
 * for a proper world-cloning solution (e.g. a template world copied via
 * your file system, or a WorldEdit schematic) — this class exists as a
 * dependency-free default that works out of the box.
 */
public class WorldSnapshot {

    private record CapturedBlock(int x, int y, int z, BlockData data) {}

    private final Cuboid region;
    private final List<CapturedBlock> captured = new ArrayList<>();
    private boolean taken = false;

    public WorldSnapshot(Cuboid region) {
        this.region = region;
    }

    /** Records the current state of every block in the region. Call this while the arena is clean. */
    public void capture() {
        captured.clear();
        for (Block block : region.getBlocks()) {
            captured.add(new CapturedBlock(block.getX(), block.getY(), block.getZ(), block.getBlockData()));
        }
        taken = true;
    }

    /** Restores every block in the region back to the captured state. */
    public void restore() {
        if (!taken) {
            throw new IllegalStateException("Cannot restore a snapshot that was never captured.");
        }
        for (CapturedBlock cb : captured) {
            Block block = region.getWorld().getBlockAt(cb.x(), cb.y(), cb.z());
            if (!block.getBlockData().equals(cb.data())) {
                block.setBlockData(cb.data(), false);
            }
        }
    }

    public boolean hasCapture() {
        return taken;
    }

    public Cuboid getRegion() {
        return region;
    }
}

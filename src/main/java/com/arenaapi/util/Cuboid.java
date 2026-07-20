package com.arenaapi.util;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * An axis-aligned cuboid region between two corners in a single world.
 * Used both for an arena's overall boundary and for tagged sub-regions
 * (plant sites, buy zones, extraction points, etc.) that specific games
 * define on top of the generic API.
 */
public class Cuboid {

    private final World world;
    private final int minX, minY, minZ;
    private final int maxX, maxY, maxZ;

    public Cuboid(Location corner1, Location corner2) {
        if (corner1.getWorld() == null || corner2.getWorld() == null) {
            throw new IllegalArgumentException("Corners must have a world set.");
        }
        if (!corner1.getWorld().equals(corner2.getWorld())) {
            throw new IllegalArgumentException("Corners must be in the same world.");
        }
        this.world = corner1.getWorld();
        this.minX = Math.min(corner1.getBlockX(), corner2.getBlockX());
        this.minY = Math.min(corner1.getBlockY(), corner2.getBlockY());
        this.minZ = Math.min(corner1.getBlockZ(), corner2.getBlockZ());
        this.maxX = Math.max(corner1.getBlockX(), corner2.getBlockX());
        this.maxY = Math.max(corner1.getBlockY(), corner2.getBlockY());
        this.maxZ = Math.max(corner1.getBlockZ(), corner2.getBlockZ());
    }

    public boolean contains(Location loc) {
        if (loc.getWorld() == null || !loc.getWorld().equals(world)) return false;
        int x = loc.getBlockX(), y = loc.getBlockY(), z = loc.getBlockZ();
        return x >= minX && x <= maxX
                && y >= minY && y <= maxY
                && z >= minZ && z <= maxZ;
    }

    public List<Block> getBlocks() {
        List<Block> blocks = new ArrayList<>();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    blocks.add(world.getBlockAt(x, y, z));
                }
            }
        }
        return blocks;
    }

    /** Number of blocks contained — useful to warn admins before a huge snapshot. */
    public long volume() {
        return (long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1);
    }

    public Location getMin() {
        return new Location(world, minX, minY, minZ);
    }

    public Location getMax() {
        return new Location(world, maxX, maxY, maxZ);
    }

    public Location getCenter() {
        return new Location(world, (minX + maxX) / 2.0, (minY + maxY) / 2.0, (minZ + maxZ) / 2.0);
    }

    public World getWorld() {
        return world;
    }
}

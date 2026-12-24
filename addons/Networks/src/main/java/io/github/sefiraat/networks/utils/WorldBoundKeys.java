package io.github.sefiraat.networks.utils;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * The maps Networks keys by {@link Location} for the server's lifetime (static ones and those on its singleton
 * items), so the entries of a world the server no longer has are forgotten in all of them at once. A block break
 * never reaches those entries, and each one keeps its world alive.
 *
 * @implNote Only concurrent maps can be tracked: async block tickers write them while the sweeps run on the main
 *           thread, and {@code removeIf} on a concurrent key set is safe against those writers.
 */
public final class WorldBoundKeys {

    private static final List<ConcurrentMap<Location, ?>> TRACKED = new CopyOnWriteArrayList<>();

    private WorldBoundKeys() {}

    public static void track(@Nonnull ConcurrentMap<Location, ?> map) {
        TRACKED.add(map);
    }

    public static void forgetWorld(@Nonnull World world) {
        forgetWhere(location -> worldOf(location) == world);
    }

    /**
     * Drops entries in worlds the server no longer has: an unloaded world, or a world that was never registered
     * with the server, such as the one Slimefun's checks place machines in.
     */
    public static void forgetUnloadedWorlds() {
        forgetWhere(location -> !isLoaded(worldOf(location)));
    }

    private static void forgetWhere(@Nonnull Predicate<Location> isDead) {
        for (ConcurrentMap<Location, ?> map : TRACKED) {
            map.keySet().removeIf(isDead);
        }
    }

    private static boolean isLoaded(@Nullable World world) {
        return world != null && Bukkit.getWorld(world.getUID()) == world;
    }

    /**
     * @implNote Paper's {@code Location#getWorld} throws once its world is unloaded instead of returning null.
     */
    @Nullable
    private static World worldOf(@Nonnull Location location) {
        try {
            return location.getWorld();
        } catch (IllegalArgumentException unloaded) {
            return null;
        }
    }
}

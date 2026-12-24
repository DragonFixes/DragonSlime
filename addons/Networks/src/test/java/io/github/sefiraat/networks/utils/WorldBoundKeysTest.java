package io.github.sefiraat.networks.utils;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class WorldBoundKeysTest {

    private static Server server;

    @BeforeAll
    static void installServer() {
        if (Bukkit.getServer() == null) {
            server = mock(Server.class);
            when(server.getLogger()).thenReturn(Logger.getLogger("WorldBoundKeysTest"));
            Bukkit.setServer(server);
        } else {
            server = Bukkit.getServer();
        }
    }

    private static World loadedWorld() {
        final World world = unregisteredWorld();
        when(server.getWorld(world.getUID())).thenReturn(world);
        return world;
    }

    private static World unregisteredWorld() {
        final World world = mock(World.class);
        when(world.getUID()).thenReturn(UUID.randomUUID());
        return world;
    }

    @Test
    void forgetWorldDropsThatWorldFromEveryTrackedMap() {
        final World kept = loadedWorld();
        final World unloading = loadedWorld();
        final ConcurrentMap<Location, String> first = new ConcurrentHashMap<>();
        final ConcurrentMap<Location, String> second = new ConcurrentHashMap<>();
        WorldBoundKeys.track(first);
        WorldBoundKeys.track(second);

        first.put(new Location(kept, 1, 2, 3), "kept");
        first.put(new Location(unloading, 1, 2, 3), "gone");
        second.put(new Location(unloading, 4, 5, 6), "gone");

        WorldBoundKeys.forgetWorld(unloading);

        assertEquals(1, first.size());
        assertTrue(first.containsKey(new Location(kept, 1, 2, 3)));
        assertTrue(second.isEmpty());
    }

    @Test
    void forgetUnloadedWorldsKeepsOnlyWorldsTheServerHas() {
        final World loaded = loadedWorld();
        final World neverRegistered = unregisteredWorld();
        final ConcurrentMap<Location, String> map = new ConcurrentHashMap<>();
        WorldBoundKeys.track(map);

        map.put(new Location(loaded, 0, 0, 0), "kept");
        map.put(new Location(neverRegistered, 0, 0, 0), "gone");
        map.put(new Location(null, 0, 0, 0), "gone");
        map.put(new UnloadedWorldLocation(), "gone");

        WorldBoundKeys.forgetUnloadedWorlds();

        assertEquals(1, map.size());
        assertTrue(map.containsKey(new Location(loaded, 0, 0, 0)));
    }

    @Test
    void sweepingWhileAnotherThreadWritesNeverThrows() throws InterruptedException {
        final World dead = unregisteredWorld();
        final ConcurrentMap<Location, Integer> map = new ConcurrentHashMap<>();
        WorldBoundKeys.track(map);
        final AtomicBoolean writing = new AtomicBoolean(true);
        final AtomicReference<Throwable> writerFailure = new AtomicReference<>();

        final Thread writer = new Thread(() -> {
            try {
                int index = 0;
                while (writing.get()) {
                    map.put(new Location(dead, index++ % 512, 0, 0), index);
                }
            } catch (Throwable failure) {
                writerFailure.set(failure);
            }
        });
        writer.start();
        for (int sweep = 0; sweep < 200; sweep++) {
            WorldBoundKeys.forgetUnloadedWorlds();
        }
        writing.set(false);
        writer.join();
        WorldBoundKeys.forgetUnloadedWorlds();

        assertNull(writerFailure.get());
        assertTrue(map.isEmpty());
    }

    /**
     * Paper's {@code Location#getWorld} throws once the world is unloaded instead of returning null.
     */
    private static final class UnloadedWorldLocation extends Location {

        UnloadedWorldLocation() {
            super(null, 7, 7, 7);
        }

        @Override
        public World getWorld() {
            throw new IllegalArgumentException("World unloaded");
        }
    }
}

package com.hydroarena.core;

import com.hydroarena.api.ArenaHandle;
import org.bukkit.Location;
import org.bukkit.World;
import org.jetbrains.annotations.ApiStatus;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@ApiStatus.Internal
public final class LiveArena implements ArenaHandle {

    private final ArenaManager manager;
    private final UUID id;
    private final World world;

    LiveArena(ArenaManager manager, UUID id, World world) {
        this.manager = manager;
        this.id = id;
        this.world = world;
    }

    @Override
    public World getWorld() {
        return world;
    }

    @Override
    public boolean isValid() {
        return manager.isLive(id);
    }

    @Override
    public UUID getId() {
        return null;
    }

    @Override
    public CompletableFuture<Void> destroyArenaAsync(Location fallbackLocation) {
        return manager.destroyArena(this, fallbackLocation);
    }
}

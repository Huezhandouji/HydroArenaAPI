package com.hydroarena.api;

import org.bukkit.Location;
import org.bukkit.World;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface ArenaHandle {

    World getWorld();

    boolean isValid();

    UUID getId();

    CompletableFuture<Void> destroyArenaAsync(Location fallbackLocation);

}

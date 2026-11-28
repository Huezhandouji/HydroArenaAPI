package com.hydroarena.api;

import org.bukkit.World;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

public interface ArenaService {

    CompletableFuture<ArenaHandle> createArenaAsync(Path worldFilePath);

    boolean isArenaWorld(World world);

}
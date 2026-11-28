package com.hydroarena.core;

import com.hydroarena.api.ArenaHandle;
import com.hydroarena.api.ArenaService;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.ApiStatus;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@ApiStatus.Internal
public final class ArenaManager implements ArenaService {

    private final NamespacedKey arenaIdKey;
    private final Plugin plugin;
    private final ArenaFileManager fileManager;

    private final Map<UUID, LiveArena> arenas = new ConcurrentHashMap<>();

    public ArenaManager(JavaPlugin plugin, Path worldsDir) {
        this.plugin = plugin;
        this.fileManager = new ArenaFileManager(worldsDir);
        this.arenaIdKey = new NamespacedKey(plugin, "arena_id");
    }

    @Override
    public CompletableFuture<ArenaHandle> createArenaAsync(Path worldFileDir) {
        UUID id = UUID.randomUUID();
        String worldName = ArenaFileManager.worldNameOf(id.toString());

        CompletableFuture<ArenaHandle> result = new CompletableFuture<>();

        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                ArenaFileManager.validateTemplate(worldFileDir);
                fileManager.copyTemplate(worldFileDir, worldName);

                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    try {
                        World world = plugin.getServer().createWorld(new WorldCreator(worldName));
                        if (world == null) {
                            throw new IllegalStateException("createWorld returned null for: " + worldName);
                        }

                        world.getPersistentDataContainer().set(arenaIdKey, PersistentDataType.STRING, id.toString());
                        LiveArena arena = new LiveArena(this, id, world);
                        arenas.put(id, arena);

                        result.complete(arena);
                    } catch (Throwable t) {
                        result.completeExceptionally(t);
                        cleanupAsync(worldName);
                    }
                });
            } catch (Throwable t) {
                result.completeExceptionally(t);
                cleanupAsync(worldName);
            }
        });
        return result;
    }

    @Override
    public boolean isArenaWorld(World world) {
        return world.getPersistentDataContainer().has(arenaIdKey, PersistentDataType.STRING);
    }

    public CompletableFuture<Void> destroyArenaOnMainThread(LiveArena arena, Location fallbackLocation) {
        // 没有这个arena，已经销毁过
        if (!arenas.remove(arena.getId(), arena))  {
            return CompletableFuture.completedFuture(null);
        }

        World world = arena.getWorld();
        // fallback为null直接送回主世界出生点
        Location fallback = fallbackLocation != null
                ? fallbackLocation
                : Bukkit.getWorlds().getFirst().getSpawnLocation();

        for (Player p : world.getPlayers()) {
            p.teleport(fallback);
        }

        boolean unloadSuccess = plugin.getServer().unloadWorld(world, false);

        CompletableFuture<Void> result = new CompletableFuture<>();

        if (!unloadSuccess) {
            arenas.put(arena.getId(), arena);
            result.completeExceptionally(new IllegalStateException("Arena destroy failed: " + arena.getId() + ". There are players in the arena, despite having made attempts to teleport."));
        }

        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                fileManager.deleteWorld(ArenaFileManager.worldNameOf(arena.getId().toString()));
                result.complete(null);
            } catch (IOException e){
                result.completeExceptionally(e);
            }
        });
        return result;
    }

    public CompletableFuture<Void> destroyArena(LiveArena arena, Location fallbackLocation) {
        CompletableFuture<Void> result = new CompletableFuture<>();

        Runnable destroyStep = () ->
                destroyArenaOnMainThread(arena, fallbackLocation)
                        .whenComplete((v, t) -> {
                            if (t != null) result.completeExceptionally(t);
                            else result.complete(null);
                        });

        if (plugin.getServer().isPrimaryThread()) {
            destroyStep.run();
        } else {
            plugin.getServer().getScheduler().runTask(plugin, destroyStep);
        }

        return result;
    }

    /** Whether an arena with this id is currently registered (LiveArena.isValid backing). */
    boolean isLive(UUID id) {
        return arenas.containsKey(id);
    }

    private void cleanupAsync(String worldName) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                fileManager.deleteWorld(worldName);
            } catch (IOException e) {
                plugin.getLogger().warning("Failed to clean up the orphan world directory '" + worldName + "' :" + e);
            }
        });
    }

    /** 清除世界目录下所有arena文件夹*/
    public void cleanupOrphansOnBoot() {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                for (Path orphan : fileManager.findOrphans(Set.of())) {
                    fileManager.deleteWorld(orphan.getFileName().toString());
                }
            } catch (IOException e) {
                plugin.getLogger().warning("Orphan arena file cleanup failed: " + e);
            }
        });
    }
}

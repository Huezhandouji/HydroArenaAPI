package com.hydroarena.core;

import com.hydroarena.util.FileUtil;
import lombok.val;
import org.jetbrains.annotations.ApiStatus;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Pattern;

@ApiStatus.Internal
public final class ArenaFileManager {

    public static final String WORLD_PREFIX = "hydroarena_";

    private static final Pattern WORLD_NAME_PATTERN = Pattern.compile(
            WORLD_PREFIX + "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$"
    );

    private static final Set<String> COPY_EXCLUSIONS = Set.of(
            "session.lock", "uid.dat", "playerdata", "stats", "advancements"
    );

    private final Path worldsDir;


    public ArenaFileManager(Path worldsDir){
        this.worldsDir = worldsDir;
    }

    public void copyTemplate(Path templateDir, String worldName) throws IOException {
        requireValidWorldName(worldName);
        Path target = worldsDir.resolve(worldName);
        if (Files.exists(target)) {
            throw new FileAlreadyExistsException(target.toString());
        }
        Files.createDirectories(worldsDir);
        FileUtil.copySubElements(templateDir, target, COPY_EXCLUSIONS);
    }

    public void deleteWorld(String worldName) throws IOException {
        requireValidWorldName(worldName);
        Path dir = worldsDir.resolve(worldName);
        if (!Files.isDirectory(dir)) return;

        FileUtil.deleteDirectory(dir);
    }

    public List<Path> findOrphans(Set<String> liveWorldNames) throws IOException {
        List<Path> orphans = new ArrayList<>();
        if (!Files.isDirectory(worldsDir)) return orphans;
        try (val stream = Files.list(worldsDir)) {
            for (Iterator<Path> it = stream.iterator(); it.hasNext(); ) {
                Path p = it.next();
                val name = p.getFileName().toString();
                if (WORLD_NAME_PATTERN.matcher(name).matches()
                        && Files.isDirectory(p)
                        && !liveWorldNames.contains(name)){
                    orphans.add(p);
                }

            }
        }
        return orphans;
    }


    public static String worldNameOf(String arenaId) {
        return WORLD_PREFIX + arenaId;
    }

    public static void validateTemplate(Path templateDir) throws IOException {
        if (!Files.isDirectory(templateDir)) {
            throw new IOException("Template is not a directory: " + templateDir);
        }
        if (!Files.isReadable(templateDir.resolve("level.dat"))) {
            throw new IOException("Template has no 'level.dat', not a world: " + templateDir);
        }
    }

    private static void requireValidWorldName(String worldName) {
        if (!WORLD_NAME_PATTERN.matcher(worldName).matches()) {
            throw new IllegalArgumentException("Not a HydroArena world name: " + worldName);
        }
    }


}

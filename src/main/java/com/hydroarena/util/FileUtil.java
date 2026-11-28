package com.hydroarena.util;


import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NonNull;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Set;

@ApiStatus.Internal
public final class FileUtil {

    private FileUtil(){}

    public static void copySubElements(Path source, Path target, Set<String> skipTopLevel) throws IOException {
        Files.createDirectories(target);

        Path src = source.toRealPath();
        Path tgt = target.toRealPath();

        if(src.equals(tgt)) return;
        if (tgt.startsWith(src)) {
            throw new IllegalArgumentException("Target directory cannot be located inside the source directory!");
        }

        Files.walkFileTree(src, new SimpleFileVisitor<>() {

            @Override
            public @NonNull FileVisitResult preVisitDirectory(@NonNull Path dir, @NonNull BasicFileAttributes attrs) throws IOException {
                Path rel = src.relativize(dir);
                if (rel.getNameCount() == 1 && skipTopLevel.contains(rel.toString())) {
                    return FileVisitResult.SKIP_SUBTREE;
                }


                Files.createDirectories(tgt.resolve(rel));
                return FileVisitResult.CONTINUE;
            }


            @Override
            public @NonNull FileVisitResult visitFile(@NonNull Path file, @NonNull BasicFileAttributes attrs) throws IOException {
                Path rel = src.relativize(file);
                if (rel.getNameCount() == 1 && skipTopLevel.contains(rel.toString())) {
                    return FileVisitResult.CONTINUE;
                }
                if (attrs.isSymbolicLink()){
                    return FileVisitResult.CONTINUE;
                }

                Path out = tgt.resolve(rel);

                Files.copy(file, out, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
                return FileVisitResult.CONTINUE;
            }

        });
    }

    public static void deleteDirectory(Path dir) throws IOException {
        Files.walkFileTree(dir, new SimpleFileVisitor<>() {
            @Override public @NonNull FileVisitResult visitFile(@NonNull Path f, @NonNull BasicFileAttributes a) throws IOException {
                Files.delete(f);
                return FileVisitResult.CONTINUE;
            }

            @Override public @NonNull FileVisitResult postVisitDirectory(@NonNull Path d, IOException e) throws IOException {
                if (e != null) throw e;
                Files.delete(d);
                return FileVisitResult.CONTINUE;
            }
        });
    }

}

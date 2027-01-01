package com.theragenx.minicase.shared.config;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Where MiniCase finds its files.
 *
 * <p>The exercise root is the folder that holds {@code catalog.json} and {@code web/}. It is
 * {@code MINICASE_ROOT}, or else the working directory, or else its parent.
 */
public final class ExerciseFiles {

    private ExerciseFiles() {
    }

    public static Path root() {
        String env = System.getenv("MINICASE_ROOT");
        if (env != null && !env.isBlank()) {
            return Path.of(env).toAbsolutePath();
        }
        Path cwd = Path.of("").toAbsolutePath();
        if (Files.exists(cwd.resolve("catalog.json"))) {
            return cwd;
        }
        Path parent = cwd.getParent();
        if (parent != null && Files.exists(parent.resolve("catalog.json"))) {
            return parent;
        }
        return cwd;
    }

    public static Path catalogFile() {
        return fromEnv("MINICASE_CATALOG", root().resolve("catalog.json"));
    }

    public static Path databaseFile() {
        return fromEnv("MINICASE_DB", root().resolve("data").resolve("minicase.db"));
    }

    public static Path webDir() {
        return root().resolve("web");
    }

    private static Path fromEnv(String name, Path fallback) {
        String env = System.getenv(name);
        return env == null || env.isBlank() ? fallback : Path.of(env).toAbsolutePath();
    }
}

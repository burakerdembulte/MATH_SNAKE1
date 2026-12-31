package com.mathsnake.logic;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Properties;


public final class SaveManager {

    private static final String DEFAULT_FILE_NAME = "mathsnake_save.properties";

    public static class SaveData {
        public final int currentLevel;
        public final int progress;
        public final int lives;
        public final int maxUnlockedLevel;
        public final int snakeLength;

        public SaveData(int currentLevel, int progress, int lives, int maxUnlockedLevel, int snakeLength) {
            this.currentLevel = clamp(currentLevel, 1, GameLevel.MAX_LEVEL);
            this.progress = clamp((progress / 20) * 20, 0, 80);
            this.lives = clamp(lives, 1, 3);
            this.maxUnlockedLevel = clamp(Math.max(maxUnlockedLevel, this.currentLevel), 1, GameLevel.MAX_LEVEL);
            this.snakeLength = clamp(snakeLength, 2, 40);
        }
    }

    private SaveManager() {
    }

    public static Path getSavePath() {
        return Paths.get(DEFAULT_FILE_NAME);
    }

    public static boolean hasSaveFile() {
        return hasSaveFile(getSavePath());
    }

    public static boolean hasSaveFile(Path path) {
        return Files.isRegularFile(path);
    }

    public static SaveData load() {
        return load(getSavePath());
    }

    public static SaveData load(Path path) {
        if (!hasSaveFile(path)) {
            return null;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            props.load(in);
            int level = parseInt(props.getProperty("currentLevel"), 1);
            int progress = parseInt(props.getProperty("progress"), 0);
            int lives = parseInt(props.getProperty("lives"), 3);
            int maxUnlocked = parseInt(props.getProperty("maxUnlockedLevel"), level);
            int snakeLength = parseInt(props.getProperty("snakeLength"), 4);
            return new SaveData(level, progress, lives, maxUnlocked, snakeLength);
        } catch (IOException e) {
            return null;
        }
    }

    public static void save(SaveData data) {
        save(data, getSavePath());
    }

    public static void save(SaveData data, Path path) {
        if (data == null) {
            return;
        }
        Properties props = new Properties();
        props.setProperty("currentLevel", String.valueOf(data.currentLevel));
        props.setProperty("progress", String.valueOf(data.progress));
        props.setProperty("lives", String.valueOf(data.lives));
        props.setProperty("maxUnlockedLevel", String.valueOf(data.maxUnlockedLevel));
        props.setProperty("snakeLength", String.valueOf(data.snakeLength));
        props.setProperty("lastSaved", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

        try {
            Path parent = path.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (OutputStream out = Files.newOutputStream(path)) {
                props.store(out, "Math Snake Save File");
            }
        } catch (IOException e) {
            System.err.println("Failed to write save file: " + e.getMessage());
        }
    }

    private static int parseInt(String raw, int fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}

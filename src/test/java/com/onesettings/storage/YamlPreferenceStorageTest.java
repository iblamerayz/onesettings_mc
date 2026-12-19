package com.onesettings.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.onesettings.model.PlayerPreferences;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class YamlPreferenceStorageTest {

    @TempDir
    Path tempDir;

    @Test
    void saveAndLoadRoundTripsPreferences() {
        YamlPreferenceStorage storage = new YamlPreferenceStorage(tempDir, Logger.getLogger("StorageTest"));
        try {
            UUID playerId = UUID.randomUUID();
            PlayerPreferences defaults = new PlayerPreferences(true, true, true, true, true);
            PlayerPreferences custom = new PlayerPreferences(false, true, false, true, false);

            storage.save(playerId, custom).join();
            PlayerPreferences loaded = storage.load(playerId, defaults).join();

            assertEquals(custom, loaded);
        } finally {
            storage.flushAndClose();
        }
    }

    @Test
    void missingFileFallsBackToDefaults() {
        YamlPreferenceStorage storage = new YamlPreferenceStorage(tempDir, Logger.getLogger("StorageTest"));
        try {
            UUID playerId = UUID.randomUUID();
            PlayerPreferences defaults = new PlayerPreferences(true, false, true, false, true);

            PlayerPreferences loaded = storage.load(playerId, defaults).join();

            assertEquals(defaults, loaded);
        } finally {
            storage.flushAndClose();
        }
    }

    @Test
    void malformedYamlRecoversWithDefaults() throws Exception {
        Path playersDir = tempDir.resolve("players");
        Files.createDirectories(playersDir);
        UUID playerId = UUID.randomUUID();
        Files.writeString(playersDir.resolve(playerId + ".yml"), ":::not: [valid: yaml", StandardCharsets.UTF_8);

        YamlPreferenceStorage storage = new YamlPreferenceStorage(tempDir, Logger.getLogger("StorageTest"));
        try {
            PlayerPreferences defaults = new PlayerPreferences(true, true, false, true, false);

            PlayerPreferences loaded = storage.load(playerId, defaults).join();

            assertEquals(defaults, loaded);
        } finally {
            storage.flushAndClose();
        }
    }

    @Test
    void corruptedPrimaryFallsBackToBackupFile() throws Exception {
        YamlPreferenceStorage storage = new YamlPreferenceStorage(tempDir, Logger.getLogger("StorageTest"));
        try {
            UUID playerId = UUID.randomUUID();
            PlayerPreferences defaults = new PlayerPreferences(true, true, true, true, true);
            PlayerPreferences custom = new PlayerPreferences(false, false, true, false, true);

            storage.save(playerId, custom).join();
            storage.save(playerId, custom).join(); // creates .bak from previous primary
            Files.writeString(tempDir.resolve("players").resolve(playerId + ".yml"), ":::broken: [yaml", StandardCharsets.UTF_8);

            PlayerPreferences loaded = storage.load(playerId, defaults).join();
            assertEquals(custom, loaded);
        } finally {
            storage.flushAndClose();
        }
    }
}

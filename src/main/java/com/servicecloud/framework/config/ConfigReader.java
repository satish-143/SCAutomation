package com.servicecloud.framework.config;

import com.servicecloud.framework.reporting.Log;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;

public final class ConfigReader {

    private static final Properties properties = new Properties();
    private static final AtomicBoolean initialized = new AtomicBoolean(false);

    private ConfigReader() {}

    private static void loadProperties(String fileName) throws Exception {
        try (InputStream classpathInput = ConfigReader.class.getClassLoader().getResourceAsStream(fileName)) {
            if (classpathInput != null) {
                properties.load(classpathInput);
                return;
            }
        }

        Path configPath = Path.of(System.getProperty("user.dir"), "src", "test", "resources", fileName);
        if (Files.exists(configPath)) {
            try (InputStream input = Files.newInputStream(configPath)) {
                properties.load(input); // Merges new properties into the existing object
            }
        } else {
            Log.warn("Warning: Configuration file not found at " + configPath);
        }
    }

    private static void ensureInitialized() {
        if (initialized.get()) {
            return;
        }
        synchronized (ConfigReader.class) {
            if (initialized.get()) {
                return;
            }
            try {
                loadProperties("config.properties");

                String env = System.getProperty("env", properties.getProperty("env", "qa")).toLowerCase();
                loadProperties(env + ".properties");
                Log.info("Configuration loaded successfully for environment: " + env.toUpperCase());
                initialized.set(true);
            } catch (Exception e) {
                Log.error("Critical Failure: Failed to initialize configuration properties", e);
                throw new RuntimeException("Failed to initialize configuration properties", e);
            }
        }
    }

    /**
     * Gets a String property. CI/CD System properties (-D) override file properties.
     */
    public static String get(String key) {
        ensureInitialized();
        // System.getProperty allows us to do: mvn test -Dbrowser=firefox
        return Optional.ofNullable(System.getProperty(key, properties.getProperty(key)))
                .map(String::trim)
                .orElseThrow(() -> {
                    IllegalArgumentException e = new IllegalArgumentException("Property key '" + key + "' is not found!");
                    Log.error("Configuration missing key: " + key, e);
                    return e;
                });
    }

    /**
     * Helper to get Boolean properties (like headless or parallel)
     */
    public static boolean getBoolean(String key) {
        return Boolean.parseBoolean(get(key));
    }

    /**
     * Helper to get Integer properties (like timeouts or thread counts)
     */
    public static int getInt(String key) {
        return Integer.parseInt(get(key));
    }

    /**
     * Reads an integer property and falls back to the given default when missing or invalid.
     */
    public static int getIntOrDefault(String key, int defaultValue) {
        try {
            return getInt(key);
        } catch (Exception ignored) {
            return defaultValue;
        }
    }
}
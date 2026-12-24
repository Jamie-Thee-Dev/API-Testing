package api.utils;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

/**
 * Settings for the run. Values come from {@code config/<environment>.properties}, where the
 * environment is {@code TEST_ENV} (default {@code dev}). An environment variable named after the
 * key, such as {@code API_BASE_URL} for {@code api.base.url}, overrides the file.
 */
public final class Config {

    private static final String DEFAULT_ENVIRONMENT = "dev";
    private static final Properties FILE = load();

    private Config() {
    }

    public static String baseUrl() {
        return get("api.base.url");
    }

    public static String contractSpec() {
        return get("contract.spec");
    }

    private static String get(String key) {
        String override = System.getenv(key.toUpperCase().replace('.', '_'));
        if (override != null && !override.isBlank()) {
            return override;
        }
        return FILE.getProperty(key);
    }

    private static Properties load() {
        String environment = System.getenv().getOrDefault("TEST_ENV", DEFAULT_ENVIRONMENT);
        String resource = "/config/" + environment + ".properties";
        try (InputStream input = Config.class.getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException("No settings file " + resource);
            }
            Properties properties = new Properties();
            properties.load(input);
            return properties;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + resource, e);
        }
    }
}

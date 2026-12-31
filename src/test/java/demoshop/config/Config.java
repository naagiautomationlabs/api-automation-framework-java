package demoshop.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** Reads config/<env>.properties. Secrets never come from a file. */
public final class Config {
    private static final Properties FILE = load(System.getProperty("env", "local"));

    private Config() {}

    /** A normal setting. -Dbase.url=... wins over the file. */
    public static String get(String key) {
        String value = System.getProperty(key, FILE.getProperty(key));
        if (value == null) throw new IllegalStateException("Missing setting: " + key);
        return value;
    }

    /** A secret. It comes from an environment variable, set by you or by the CI server. */
    public static String secret(String name) {
        String value = System.getenv(name);
        // The local practice API has no environment variable. It gives us its own secret here.
        if (value == null || value.isBlank()) value = System.getProperty(name);
        if (value == null) throw new IllegalStateException("Set the variable " + name);
        return value;
    }

    private static Properties load(String env) {
        try (InputStream in = Config.class.getResourceAsStream("/config/" + env + ".properties")) {
            if (in == null) throw new IllegalStateException("No settings for env: " + env);
            Properties p = new Properties();
            p.load(in);
            return p;
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read settings for env: " + env, e);
        }
    }
}

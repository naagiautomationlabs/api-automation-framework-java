package demoshop.data;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Reads a payload from src/test/resources/payloads. Useful for large bodies that rarely change. */
public final class JsonFile {
    private JsonFile() {}

    public static String read(String name) {
        try (InputStream in = JsonFile.class.getResourceAsStream("/payloads/" + name)) {
            if (in == null) throw new IllegalArgumentException("No payload file: " + name);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}

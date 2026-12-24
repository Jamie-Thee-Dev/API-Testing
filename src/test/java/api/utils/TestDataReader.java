package api.utils;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/** Reads a JSON request body from {@code src/test/resources/testdata}. */
public final class TestDataReader {

    private TestDataReader() {
    }

    public static String read(String fileName) {
        String resource = "/testdata/" + fileName;
        try (InputStream input = TestDataReader.class.getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException("No test data file " + resource);
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + resource, e);
        }
    }
}

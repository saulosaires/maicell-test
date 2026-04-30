package demo;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
@ActiveProfiles("xml")
class FileTransferXmlFlowTest {

    private static final Path ROOT = createTempDir("xml-flow-");
    private static final Path INPUT = ROOT.resolve("input");
    private static final Path TXT_OUTPUT = ROOT.resolve("output-txt");
    private static final Path LARGE_OUTPUT = ROOT.resolve("output-large");
    private static final Path OTHER_OUTPUT = ROOT.resolve("output-other");

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("app.file-transfer.source-dir", INPUT::toString);
        registry.add("app.file-transfer.target-txt-dir", TXT_OUTPUT::toString);
        registry.add("app.file-transfer.target-large-dir", LARGE_OUTPUT::toString);
        registry.add("app.file-transfer.target-other-dir", OTHER_OUTPUT::toString);
        registry.add("app.file-transfer.poller-fixed-delay-ms", () -> "200");
        registry.add("app.file-transfer.large-file-threshold-bytes", () -> "100");
    }

    @Test
    void transfersTxtFileUsingTimestampedName() throws Exception {
        java.nio.file.Files.createDirectories(INPUT);
        java.nio.file.Files.writeString(INPUT.resolve("order.txt"), "hello-xml", StandardCharsets.UTF_8);

        Path transferred = waitForFirstFile(TXT_OUTPUT, Duration.ofSeconds(10));
        assertThat(transferred.getFileName().toString()).endsWith("_order.txt");
        assertThat(java.nio.file.Files.readString(transferred, StandardCharsets.UTF_8)).isEqualTo("hello-xml");
    }

    @AfterAll
    static void cleanup() throws IOException {
        if (java.nio.file.Files.exists(ROOT)) {
            try (Stream<Path> paths = java.nio.file.Files.walk(ROOT)) {
                paths.sorted(Comparator.reverseOrder())
                        .forEach(path -> {
                            try {
                                java.nio.file.Files.deleteIfExists(path);
                            }
                            catch (IOException ignored) {
                            }
                        });
            }
        }
    }

    private static Path waitForFirstFile(Path directory, Duration timeout) throws Exception {
        Instant deadline = Instant.now().plus(timeout);
        while (Instant.now().isBefore(deadline)) {
            if (java.nio.file.Files.exists(directory)) {
                try (Stream<Path> files = java.nio.file.Files.list(directory)) {
                    Path first = files.findFirst().orElse(null);
                    if (first != null) {
                        return first;
                    }
                }
            }
            Thread.sleep(200);
        }
        throw new IllegalStateException("No file transferred to " + directory);
    }

    private static Path createTempDir(String prefix) {
        try {
            return java.nio.file.Files.createTempDirectory(prefix);
        }
        catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }
}


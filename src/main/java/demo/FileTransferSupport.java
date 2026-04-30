package demo;

import java.io.File;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.integration.file.FileHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;

public class FileTransferSupport {

    private static final Logger LOGGER = LoggerFactory.getLogger(FileTransferSupport.class);

    private final FileTransferProperties properties;
    private final DateTimeFormatter formatter;

    public FileTransferSupport(FileTransferProperties properties) {
        this.properties = properties;
        this.formatter = DateTimeFormatter.ofPattern(properties.getTimestampPattern(), Locale.ROOT)
                .withZone(ZoneOffset.UTC);
    }


    public Message<File> addTimestampedFilenameFromFile(File file) {
        String stampedName = formatter.format(Instant.now()) + "_" + file.getName();
        return MessageBuilder.withPayload(file)
                .setHeader("renamedFilename", stampedName)
                .setHeader(FileHeaders.FILENAME, stampedName)
                .build();
    }

    public String routeKey(File file) {
        String extension = extension(file.getName());
        if ("txt".equals(extension)) {
            return "TXT";
        }
        if (file.length() >= properties.getLargeFileThresholdBytes()) {
            return "LARGE";
        }
        return "OTHER";
    }

    private String extension(String name) {
        int index = name.lastIndexOf('.');
        if (index < 0 || index == name.length() - 1) {
            return "none";
        }
        return name.substring(index + 1).toLowerCase(Locale.ROOT);
    }

    public Message<File> audit(Message<File> message) {
        File file = message.getPayload();
        String entry = String.format(Locale.ROOT,
                "{\"event\":\"file-transfer\",\"originalFilename\":\"%s\",\"renamedFilename\":\"%s\",\"fileSize\":%d,\"ingestionTimestamp\":\"%s\",\"routeKey\":\"%s\",\"extension\":\"%s\"}",
                message.getHeaders().get("originalFilename"),
                message.getHeaders().get("renamedFilename"),
                file.length(),
                message.getHeaders().get("ingestionTimestamp"),
                message.getHeaders().get("routeKey"),
                message.getHeaders().get("routeExtension"));
        LOGGER.info(entry);
        return message;
    }
}


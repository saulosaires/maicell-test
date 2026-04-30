package demo;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FileTransferCommonConfig {

    @Bean
    FileTransferSupport fileTransferSupport(FileTransferProperties properties) {
        return new FileTransferSupport(properties);
    }
}


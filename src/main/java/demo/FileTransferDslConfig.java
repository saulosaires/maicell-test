package demo;

import java.io.File;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.integration.channel.DirectChannel;
import org.springframework.integration.dsl.IntegrationFlow;
import org.springframework.integration.dsl.Pollers;
import org.springframework.integration.file.dsl.Files;
import org.springframework.integration.file.support.FileExistsMode;
import org.springframework.messaging.MessageChannel;

@Configuration
@Profile("dsl")
public class FileTransferDslConfig {

    @Bean
    IntegrationFlow dslFileTransferFlow(FileTransferProperties properties, FileTransferSupport support) {
        return IntegrationFlow.from(
                        Files.inboundAdapter(properties.getSourceDirFile()).autoCreateDirectory(true),
                        c -> c.poller(Pollers.fixedDelay(properties.getPollerFixedDelayMs())))
                .transform(File.class, support::addTimestampedFilenameFromFile)
                .enrich(e -> e
                        .headerExpression("originalFilename", "payload.name")
                        .headerExpression("fileSize", "payload.length()")
                        .headerExpression("ingestionTimestamp", "T(java.time.Instant).now().toString()"))
                .enrichHeaders(h -> h
                        .headerExpression("routeExtension", "payload.name.contains('.') ? payload.name.substring(payload.name.lastIndexOf('.') + 1).toLowerCase() : 'none'")
                        .headerFunction("routeKey", m -> support.routeKey((File) m.getPayload())))
                .handle(support, "audit")
                .route("headers.routeKey", r -> r
                        .channelMapping("TXT", "dslTxtChannel")
                        .channelMapping("LARGE", "dslLargeChannel")
                        .channelMapping("OTHER", "dslOtherChannel"))
                .get();
    }

    @Bean
    MessageChannel dslTxtChannel() {
        return new DirectChannel();
    }

    @Bean
    MessageChannel dslLargeChannel() {
        return new DirectChannel();
    }

    @Bean
    MessageChannel dslOtherChannel() {
        return new DirectChannel();
    }

    @Bean
    IntegrationFlow dslTxtOutboundFlow(FileTransferProperties properties) {
        return IntegrationFlow.from("dslTxtChannel")
                .handle(Files.outboundAdapter(properties.getTargetTxtDirFile())
                        .autoCreateDirectory(true)
                        .fileExistsMode(FileExistsMode.REPLACE)
                        .deleteSourceFiles(false))
                .get();
    }

    @Bean
    IntegrationFlow dslLargeOutboundFlow(FileTransferProperties properties) {
        return IntegrationFlow.from("dslLargeChannel")
                .handle(Files.outboundAdapter(properties.getTargetLargeDirFile())
                        .autoCreateDirectory(true)
                        .fileExistsMode(FileExistsMode.REPLACE)
                        .deleteSourceFiles(false))
                .get();
    }

    @Bean
    IntegrationFlow dslOtherOutboundFlow(FileTransferProperties properties) {
        return IntegrationFlow.from("dslOtherChannel")
                .handle(Files.outboundAdapter(properties.getTargetOtherDirFile())
                        .autoCreateDirectory(true)
                        .fileExistsMode(FileExistsMode.REPLACE)
                        .deleteSourceFiles(false))
                .get();
    }
}


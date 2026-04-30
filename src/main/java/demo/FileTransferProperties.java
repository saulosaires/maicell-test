package demo;

import java.io.File;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.file-transfer")
public class FileTransferProperties {

    private String sourceDir;
    private String targetTxtDir;
    private String targetLargeDir;
    private String targetOtherDir;
    private long pollerFixedDelayMs;
    private long largeFileThresholdBytes;
    private String timestampPattern;

    public String getSourceDir() {
        return sourceDir;
    }

    public void setSourceDir(String sourceDir) {
        this.sourceDir = sourceDir;
    }

    public String getTargetTxtDir() {
        return targetTxtDir;
    }

    public void setTargetTxtDir(String targetTxtDir) {
        this.targetTxtDir = targetTxtDir;
    }

    public String getTargetLargeDir() {
        return targetLargeDir;
    }

    public void setTargetLargeDir(String targetLargeDir) {
        this.targetLargeDir = targetLargeDir;
    }

    public String getTargetOtherDir() {
        return targetOtherDir;
    }

    public void setTargetOtherDir(String targetOtherDir) {
        this.targetOtherDir = targetOtherDir;
    }

    public long getPollerFixedDelayMs() {
        return pollerFixedDelayMs;
    }

    public void setPollerFixedDelayMs(long pollerFixedDelayMs) {
        this.pollerFixedDelayMs = pollerFixedDelayMs;
    }

    public long getLargeFileThresholdBytes() {
        return largeFileThresholdBytes;
    }

    public void setLargeFileThresholdBytes(long largeFileThresholdBytes) {
        this.largeFileThresholdBytes = largeFileThresholdBytes;
    }

    public String getTimestampPattern() {
        return timestampPattern;
    }

    public void setTimestampPattern(String timestampPattern) {
        this.timestampPattern = timestampPattern;
    }

    public File getSourceDirFile() {
        return new File(this.sourceDir);
    }

    public File getTargetTxtDirFile() {
        return new File(this.targetTxtDir);
    }

    public File getTargetLargeDirFile() {
        return new File(this.targetLargeDir);
    }

    public File getTargetOtherDirFile() {
        return new File(this.targetOtherDir);
    }
}


package com.apoorv.musicorganizer.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;

@ConfigurationProperties(prefix = "music-organizer")
public class MusicOrganizerProperties {

    private Path sourceFolder;
    private Path outputFolder;
    private Path csvFile;
    private boolean moveFiles;
    private boolean useExistingCsv;
    private Path ffprobePath;
    private int musicbrainzMaxRetries;
    private long musicbrainzRetryDelayMs;
    private boolean discogsEnabled;
    private String discogsApiToken;
    private int discogsMaxRetries;
    private long discogsRetryDelayMs;

    public Path getSourceFolder() {
        return sourceFolder;
    }

    public void setSourceFolder(Path sourceFolder) {
        this.sourceFolder = sourceFolder;
    }

    public Path getOutputFolder() {
        return outputFolder;
    }

    public void setOutputFolder(Path targetFolder) {
        this.outputFolder = targetFolder;
    }

    public Path getCsvFile() {
        return csvFile;
    }

    public void setCsvFile(Path csvFile) {
        this.csvFile = csvFile;
    }

    public boolean isMoveFiles() {
        return moveFiles;
    }

    public void setMoveFiles(boolean moveFiles) {
        this.moveFiles = moveFiles;
    }

    public boolean isUseExistingCsv() {
        return useExistingCsv;
    }

    public void setUseExistingCsv(boolean useExistingCsv) {
        this.useExistingCsv = useExistingCsv;
    }

    public Path getFfprobePath() {
        return ffprobePath;
    }

    public void setFfprobePath(Path ffprobePath) {
        this.ffprobePath = ffprobePath;
    }

    public int getMusicbrainzMaxRetries() {
        return musicbrainzMaxRetries;
    }

    public void setMusicbrainzMaxRetries(int musicbrainzMaxRetries) {
        this.musicbrainzMaxRetries = musicbrainzMaxRetries;
    }

    public long getMusicbrainzRetryDelayMs() {
        return musicbrainzRetryDelayMs;
    }

    public void setMusicbrainzRetryDelayMs(long musicbrainzRetryDelayMs) {
        this.musicbrainzRetryDelayMs = musicbrainzRetryDelayMs;
    }

    public boolean isDiscogsEnabled() {

        return discogsEnabled;
    }

    public void setDiscogsEnabled(boolean discogsEnabled) {
        this.discogsEnabled = discogsEnabled;
    }

    public String getDiscogsApiToken() {
        return discogsApiToken;
    }

    public void setDiscogsApiToken(String discogsApiToken) {
        this.discogsApiToken = discogsApiToken;
    }

    public int getDiscogsMaxRetries() {
        return discogsMaxRetries;
    }

    public void setDiscogsMaxRetries(int discogsMaxRetries) {
        this.discogsMaxRetries = discogsMaxRetries;
    }

    public long getDiscogsRetryDelayMs() {
        return discogsRetryDelayMs;
    }

    public void setDiscogsRetryDelayMs(long discogsRetryDelayMs) {
        this.discogsRetryDelayMs = discogsRetryDelayMs;
    }
}

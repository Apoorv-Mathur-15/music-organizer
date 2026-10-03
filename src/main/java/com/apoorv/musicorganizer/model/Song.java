package com.apoorv.musicorganizer.model;

import java.nio.file.Path;

public class Song {

    private final Path filePath;
    private final String fileName;
    private AudioMetadata metadata;
    private ClassificationResult classification;

    private boolean duplicate;
    private Path duplicateOf;

    public Song(Path filePath) {
        this.filePath = filePath;
        this.fileName = filePath.getFileName().toString();
    }

    public Path getFilePath() {
        return filePath;
    }

    public String getFileName() {
        return fileName;
    }

    public AudioMetadata getMetadata() {
        return metadata;
    }

    public void setMetadata(AudioMetadata metadata) {
        this.metadata = metadata;
    }

    public ClassificationResult getClassification() {
        return classification;
    }

    public void setClassification(ClassificationResult classification) {
        this.classification = classification;
    }

    public boolean isDuplicate() {
        return duplicate;
    }

    public void setDuplicate(boolean duplicate) {
        this.duplicate = duplicate;
    }

    public Path getDuplicateOf() {
        return duplicateOf;
    }

    public void setDuplicateOf(Path duplicateOf) {
        this.duplicateOf = duplicateOf;
    }
}

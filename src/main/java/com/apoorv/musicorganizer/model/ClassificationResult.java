package com.apoorv.musicorganizer.model;

public record ClassificationResult(ClassificationCategory category, String targetName,
                                   ClassificationConfidence confidence, ClassificationSource source) {

}

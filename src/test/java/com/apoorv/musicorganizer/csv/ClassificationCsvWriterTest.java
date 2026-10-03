package com.apoorv.musicorganizer.csv;

import com.apoorv.musicorganizer.config.MusicOrganizerProperties;
import com.apoorv.musicorganizer.model.*;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ClassificationCsvWriterTest {

    @Test
    void shouldWriteReclassifiedSongsWithoutChangingRecordCount() throws Exception {
        Path outputFile = Files.createTempFile("classification-discogs-test", ".csv");

        try {
            MusicOrganizerProperties properties = new MusicOrganizerProperties();
            ClassificationCsvWriter writer = new ClassificationCsvWriter(properties);
            Song originalSong = new Song(Path.of("D:/Music/Nazar Ke Samne.mp3"));
            originalSong.setMetadata(new AudioMetadata("Nazar Ke Samne", "Kumar Sanu", null, 300.0));
            originalSong.setClassification(new ClassificationResult(ClassificationCategory.UNKNOWN, null, ClassificationConfidence.LOW, ClassificationSource.UNKNOWN));
            Song reclassifiedSong = new Song(Path.of("D:/Music/Nazar Ke Samne.mp3"));
            reclassifiedSong.setMetadata(originalSong.getMetadata());
            reclassifiedSong.setClassification(new ClassificationResult(ClassificationCategory.MOVIE, "Aashiqui", ClassificationConfidence.MEDIUM, ClassificationSource.DISCOGS));
            writer.writeReclassified(List.of(originalSong), List.of(reclassifiedSong), outputFile);
            List<String> lines = Files.readAllLines(outputFile, StandardCharsets.UTF_8);
            assertEquals(2, lines.size());
            assertTrue(lines.get(0).contains("duplicate"));
            assertTrue(lines.get(1).contains("\"MOVIE\""));
            assertTrue(lines.get(1).contains("\"Aashiqui\""));
            assertTrue(lines.get(1).contains("\"DISCOGS\""));
        } finally {
            Files.deleteIfExists(outputFile);
        }
    }
}
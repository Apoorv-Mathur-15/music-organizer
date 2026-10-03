package com.apoorv.musicorganizer.csv;

import com.apoorv.musicorganizer.config.MusicOrganizerProperties;
import com.apoorv.musicorganizer.model.AudioMetadata;
import com.apoorv.musicorganizer.model.ClassificationCategory;
import com.apoorv.musicorganizer.model.ClassificationResult;
import com.apoorv.musicorganizer.model.Song;
import org.springframework.stereotype.Component;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class ClassificationCsvWriter {

    private final MusicOrganizerProperties properties;

    public ClassificationCsvWriter(MusicOrganizerProperties properties) {
        this.properties = properties;
    }

    public void write(List<Song> songs) {
        Path csvFile = properties.getCsvFile();
        try {
            Path parentDirectory = csvFile.getParent();
            if (parentDirectory != null) {
                Files.createDirectories(parentDirectory);
            }
            try (BufferedWriter writer = Files.newBufferedWriter(csvFile, StandardCharsets.UTF_8)) {
                writer.write("file_path,file_name,title,artist,album,duration,category,target,confidence,source,duplicate,duplicate_of");

                writer.newLine();

                for (Song song : songs) {
                    writeSong(writer, song);
                }
            }

            System.out.println("CSV generated successfully:");
            System.out.println("  " + csvFile);
            System.out.println("  Records: " + songs.size());

        } catch (IOException e) {
            throw new RuntimeException("Failed to write classification CSV: " + csvFile, e);
        }
    }

    private void writeSong(BufferedWriter writer, Song song) throws IOException {
        AudioMetadata metadata = song.getMetadata();
        ClassificationResult classification = song.getClassification();

        String title = metadata != null ? metadata.title() : null;
        String artist = metadata != null ? metadata.artist() : null;
        String album = metadata != null ? metadata.album() : null;
        String duration = metadata != null && metadata.duration() != null ? metadata.duration().toString() : null;
        String category = classification != null ? classification.category().name() : null;
        String target = classification != null ? classification.targetName() : null;
        String confidence = classification != null ? classification.confidence().name() : null;
        String source = classification != null ? classification.source().name() : null;
        String duplicate = Boolean.toString(song.isDuplicate());
        String duplicateOf = song.getDuplicateOf() != null ? song.getDuplicateOf().toString() : null;

        writer.write(csvValue(song.getFilePath().toString()));
        writer.write(",");
        writer.write(csvValue(song.getFileName()));
        writer.write(",");
        writer.write(csvValue(title));
        writer.write(",");
        writer.write(csvValue(artist));
        writer.write(",");
        writer.write(csvValue(album));
        writer.write(",");
        writer.write(csvValue(duration));
        writer.write(",");
        writer.write(csvValue(category));
        writer.write(",");
        writer.write(csvValue(target));
        writer.write(",");
        writer.write(csvValue(confidence));
        writer.write(",");
        writer.write(csvValue(source));
        writer.write(",");
        writer.write(csvValue(duplicate));
        writer.write(",");
        writer.write(csvValue(duplicateOf));
        writer.newLine();
    }

    private String csvValue(String value) {
        if (value == null)
            return "";

        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }

    public void writeReclassified(List<Song> allSongs, List<Song> reclassifiedSongs, Path outputFile) {

        Map<Path, Song> reclassifiedByPath = new HashMap<>();

        for (Song song : reclassifiedSongs) {
            reclassifiedByPath.put(song.getFilePath(), song);
        }

        try (BufferedWriter writer = Files.newBufferedWriter(outputFile, StandardCharsets.UTF_8)) {
            writer.write("file_path,file_name,title,artist,album,duration,category,target,confidence,source,duplicate,duplicate_of");
            writer.newLine();
            for (Song originalSong : allSongs) {
                Song outputSong = originalSong;
                Song reclassifiedSong = reclassifiedByPath.get(originalSong.getFilePath());

                if (reclassifiedSong != null && reclassifiedSong.getClassification() != null && reclassifiedSong.getClassification().category() != ClassificationCategory.UNKNOWN) {

                    outputSong = reclassifiedSong;
                }
                writeSong(writer, outputSong);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to write reclassified CSV: " + outputFile, e);
        }
        System.out.println();
        System.out.println("Reclassified CSV generated successfully:");
        System.out.println("  " + outputFile);
        System.out.println("  Records: " + allSongs.size());
    }
}

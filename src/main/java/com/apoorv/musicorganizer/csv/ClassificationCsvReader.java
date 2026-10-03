package com.apoorv.musicorganizer.csv;

import com.apoorv.musicorganizer.config.MusicOrganizerProperties;
import com.apoorv.musicorganizer.model.*;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Component
public class ClassificationCsvReader {
    private final MusicOrganizerProperties properties;

    public ClassificationCsvReader(MusicOrganizerProperties properties) {
        this.properties = properties;
    }

    public List<Song> readUnknownSongs() {
        Path csvFile = properties.getCsvFile();
        if (!Files.exists(csvFile))
            throw new RuntimeException("Classification CSV does not exist: " + csvFile);

        List<Song> unknownSongs = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(csvFile, StandardCharsets.UTF_8)) {
            String headerLine = reader.readLine();
            if (headerLine == null || headerLine.isBlank())
                throw new RuntimeException("Classification CSV is empty");

            List<String> headers = parseCsvLine(headerLine);
            int filePathIndex = findColumn(headers, "file_path");
            int titleIndex = findColumn(headers, "title");
            int artistIndex = findColumn(headers, "artist");
            int albumIndex = findColumn(headers, "album");
            int durationIndex = findColumn(headers, "duration");
            int categoryIndex = findColumn(headers, "category");

            validateColumn(filePathIndex, "file_path");
            validateColumn(categoryIndex, "category");

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank())
                    continue;
                List<String> values = parseCsvLine(line);
                String category = getValue(values, categoryIndex);
                if (!ClassificationCategory.UNKNOWN.name().equalsIgnoreCase(category))
                    continue;
                String filePath = getValue(values, filePathIndex);
                if (filePath == null || filePath.isBlank())
                    continue;
                String title = getValue(values, titleIndex);
                String artist = getValue(values, artistIndex);
                String album = getValue(values, albumIndex);
                String durationValue = getValue(values, durationIndex);
                Double duration = parseDuration(durationValue);
                Song song = new Song(Path.of(filePath));
                song.setMetadata(new AudioMetadata(emptyToNull(title), emptyToNull(artist), emptyToNull(album), duration));

                unknownSongs.add(song);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to read classification CSV: " + csvFile, e);
        }
        return unknownSongs;
    }

    private String emptyToNull(String value) {
        if (value == null || value.isBlank())
            return null;
        return value;
    }

    private Double parseDuration(String value) {
        if (value == null || value.isBlank())
            return null;
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String getValue(List<String> values, int index) {
        if (index < 0 || index >= values.size())
            return null;
        String value = values.get(index);
        if (value == null || value.isBlank())
            return null;
        return value.trim();
    }

    private void validateColumn(int index, String columnName) {
        if (index < 0)
            throw new RuntimeException("Required CSV column not found: " + columnName);
    }

    private int findColumn(List<String> headers, String columnName) {
        for (int i = 0; i < headers.size(); i++) {
            if (columnName.equalsIgnoreCase(headers.get(i).trim()))
                return i;
        }
        return -1;
    }

    private List<String> parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean insideQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char currentChar = line.charAt(i);
            if (currentChar == '"') {
                if (insideQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else
                    insideQuotes = !insideQuotes;
            } else if (currentChar == ',' && !insideQuotes) {
                values.add(current.toString());
                current.setLength(0);
            } else
                current.append(currentChar);
        }
        values.add(current.toString());

        return values;
    }

    public List<Song> readAllSongs() {
        Path csvFile = properties.getCsvFile();
        if (!Files.exists(csvFile))
            throw new RuntimeException("Classification CSV does not exist: " + csvFile);
        List<Song> songs = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(csvFile, StandardCharsets.UTF_8)) {
            String headerLine = reader.readLine();
            if (headerLine == null || headerLine.isBlank())
                throw new RuntimeException("Classification CSV is empty: " + csvFile);
            List<String> headers = parseCsvLine(headerLine);

            int filePathIndex = findColumn(headers, "file_path");
            int titleIndex = findColumn(headers, "title");
            int artistIndex = findColumn(headers, "artist");
            int albumIndex = findColumn(headers, "album");
            int durationIndex = findColumn(headers, "duration");
            int categoryIndex = findColumn(headers, "category");
            int targetIndex = findColumn(headers, "target");
            int confidenceIndex = findColumn(headers, "confidence");
            int sourceIndex = findColumn(headers, "source");

            validateColumn(filePathIndex, "file_path");
            validateColumn(categoryIndex, "category");

            String line;

            while ((line = reader.readLine()) != null) {
                if (line.isBlank())
                    continue;
                List<String> values = parseCsvLine(line);
                String filePath = getValue(values, filePathIndex);
                if (filePath == null || filePath.isBlank())
                    continue;

                Song song = new Song(Path.of(filePath));
                String title = getValue(values, titleIndex);
                String artist = getValue(values, artistIndex);
                String album = getValue(values, albumIndex);
                String durationValue = getValue(values, durationIndex);
                song.setMetadata(new AudioMetadata(emptyToNull(title), emptyToNull(artist), emptyToNull(album), parseDuration(durationValue)));

                String category = getValue(values, categoryIndex);
                ClassificationResult classification = buildClassification(category, getValue(values, targetIndex), getValue(values, confidenceIndex), getValue(values, sourceIndex));
                song.setClassification(classification);
                songs.add(song);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to read classification CSV: " + csvFile, e);
        }
        return songs;
    }

    private ClassificationResult buildClassification(String category, String target, String confidence, String source) {
        if (category == null || category.isBlank())
            return null;
        try {
            ClassificationCategory categoryClass = ClassificationCategory.valueOf(category.toUpperCase());
            ClassificationConfidence confidenceClass = confidence == null || confidence.isBlank() ? ClassificationConfidence.LOW : ClassificationConfidence.valueOf(confidence.toUpperCase());
            ClassificationSource sourceClass = source == null || source.isBlank() ? ClassificationSource.UNKNOWN : ClassificationSource.valueOf(source);

            return new ClassificationResult(categoryClass, emptyToNull(target), confidenceClass, sourceClass);
        } catch (IllegalArgumentException e) {
            throw new RuntimeException("Invalid classification data in CSV: " + category, e);
        }
    }
}

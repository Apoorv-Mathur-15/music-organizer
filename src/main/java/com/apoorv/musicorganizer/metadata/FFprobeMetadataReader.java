package com.apoorv.musicorganizer.metadata;

import com.apoorv.musicorganizer.config.MusicOrganizerProperties;
import com.apoorv.musicorganizer.model.AudioMetadata;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

@Component
public class FFprobeMetadataReader {

    private final MusicOrganizerProperties properties;
    private final ObjectMapper objectMapper;

    public FFprobeMetadataReader(MusicOrganizerProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    private String clean(String value) {

        if (value == null)
            return null;

        return value
                .replace("\uFEFF", "")
                .replace("∩╗┐", "")
                .trim();
    }

    private Double parseDuration(String duration) {

        if (duration == null || duration.isBlank())
            return null;

        try {
            return Double.parseDouble(duration);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public AudioMetadata read(Path audioFile) {

        ProcessBuilder processBuilder = new ProcessBuilder(
                properties.getFfprobePath().toString(),
                "-v", "quiet",
                "-print_format", "json",
                "-show_format",
                audioFile.toString()
        );

        try {
            Process process = processBuilder.start();

            String output = new String(
                    process.getInputStream().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            String errorOutput = new String(
                    process.getErrorStream().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new RuntimeException("FFprobe failed with exit code " + exitCode + ": " + errorOutput);
            }

            if (output.isBlank()) {
                throw new RuntimeException("FFprobe returned no metadata/output");
            }
            FFprobeResponse response = objectMapper.readValue(output, FFprobeResponse.class);

            if (response == null || response.format == null) {
                return new AudioMetadata(null, null, null, null);
            }

            String title = null;
            String artist = null;
            String album = null;

            if (response.format.tags != null) {
                title = clean(response.format.tags.title);
                artist = clean(response.format.tags.artist);
                album = clean(response.format.tags.album);
            }

            Double duration = parseDuration(response.format.duration);

            return new AudioMetadata(
                    title,
                    artist,
                    album,
                    duration
            );
        } catch (Exception e) {
            throw new RuntimeException("Failed to read metadata from: " + audioFile, e);
        }
    }

    private static class FFprobeResponse {

        public FFprobeFormat format;

    }

    private static class FFprobeFormat {

        public String duration;
        public FFprobeTags tags;

    }

    private static class FFprobeTags {

        public String title;
        public String artist;
        public String album;

    }
}

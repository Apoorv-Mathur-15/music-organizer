package com.apoorv.musicorganizer.scanner;

import com.apoorv.musicorganizer.model.Song;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

@Component
public class AudioFileScanner {
    private static final Set<String> AUDIO_EXTENSTIONS = Set.of(".mp3", ".m4a", ".flac", ".wav", ".ogg", ".aac", ".wma");

    public List<Song> scan(Path sourceFolder) {
        if (!Files.exists(sourceFolder)) {
            throw new IllegalArgumentException("Source path is not a directory: " + sourceFolder);
        }
        if (!Files.isDirectory(sourceFolder)) {
            throw new IllegalArgumentException("Source folder is not a directory: " + sourceFolder);
        }

        try (Stream<Path> paths = Files.walk(sourceFolder)) {
            return paths
                    .filter(Files::isRegularFile)
                    .filter(this::isAudioFile)
                    .map(Song::new)
                    .toList();
        } catch (Exception e) {
            throw new RuntimeException("Failed to scan source folder: " + sourceFolder, e);
        }
    }

    private boolean isAudioFile(Path path) {
        String fileName = path.getFileName().toString().toLowerCase();
        return AUDIO_EXTENSTIONS.stream().anyMatch(fileName::endsWith);
    }
}

package com.apoorv.musicorganizer.duplicate;

import com.apoorv.musicorganizer.classification.FilenameParser;
import com.apoorv.musicorganizer.classification.TextNormalizer;
import com.apoorv.musicorganizer.model.AudioMetadata;
import com.apoorv.musicorganizer.model.ClassificationCategory;
import com.apoorv.musicorganizer.model.ClassificationResult;
import com.apoorv.musicorganizer.model.Song;
import com.apoorv.musicorganizer.musicbrainz.MusicBrainzTitleCleaner;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class DuplicateKeyBuilder {

    private final TextNormalizer normalizer;
    private final MusicBrainzTitleCleaner titleCleaner;
    private final FilenameParser filenameParser;

    public DuplicateKeyBuilder(TextNormalizer normalizer, MusicBrainzTitleCleaner titleCleaner, FilenameParser filenameParser) {
        this.normalizer = normalizer;
        this.titleCleaner = titleCleaner;
        this.filenameParser = filenameParser;
    }

    public List<String> buildKeys(Song song) {
        List<String> keys = new ArrayList<>();

        if (song == null)
            return keys;
        String title = null;
        String artist = null;

        // --------------------------------------------------
        // KEY 1 - TITLE + ARTIST
        // --------------------------------------------------

        // --------------------------------------------------
        // 1. Prefer audio metadata
        // --------------------------------------------------

        AudioMetadata metadata = song.getMetadata();
        if (metadata != null) {
            title = metadata.title();
            artist = metadata.artist();
        }

        // --------------------------------------------------
        // 2. Fall back to filename
        // --------------------------------------------------

        if (title == null || title.isBlank() || artist == null || artist.isBlank()) {
            FilenameParser.FilenameInfo filenameInfo = filenameParser.extractTitleArtist(song.getFileName());

            if (filenameInfo != null) {
                if (title == null || title.isBlank())
                    title = filenameInfo.title();
                if (artist == null || artist.isBlank())
                    artist = filenameInfo.artist();
            }
        }

        // --------------------------------------------------
        // 3. We need both title and artist
        // --------------------------------------------------

        if (title != null && !title.isBlank() && artist != null && !artist.isBlank()) {
            // --------------------------------------------------
            // 4. Clean title
            // --------------------------------------------------

            String cleanedTitle = titleCleaner.clean(title);
            if (cleanedTitle != null && !cleanedTitle.isBlank()) {
                // --------------------------------------------------
                // 5. Normalize title + artist
                // --------------------------------------------------

                String normalizedTitle = normalizer.normalize(cleanedTitle);
                String normalizedArtist = normalizer.normalize(artist);
                if (!normalizedTitle.isBlank() && !normalizedArtist.isBlank()) {
                    keys.add("TITLE_ARTIST|" + normalizedTitle + "|" + normalizedArtist);
                }
            }
        }

        // --------------------------------------------------
        // KEY 2 - TITLE + MOVIE
        // --------------------------------------------------

        ClassificationResult classification = song.getClassification();
        if (classification != null && classification.category() == ClassificationCategory.MOVIE) {
            String movieName = classification.targetName();
            String fileNameTitle = extractFilenameTitle(song.getFileName());

            if (fileNameTitle != null && !fileNameTitle.isBlank() && movieName != null && !movieName.isBlank()) {
                String cleanedTitle = titleCleaner.clean(fileNameTitle);
                if (cleanedTitle != null && !cleanedTitle.isBlank()) {
                    String normalizedTitle = normalizer.normalize(cleanedTitle);
                    String normalizedMovie = normalizer.normalize(movieName);
                    if (!normalizedTitle.isBlank() && !normalizedMovie.isBlank()) {
                        keys.add("TITLE_MOVIE|" + normalizedTitle + "|" + normalizedMovie);
                    }
                }
            }
        }

        return keys;
    }

    private String extractFilenameTitle(String fileName) {
        if (fileName == null || fileName.isBlank())
            return null;
        String name = fileName;

        int entensionIndex = name.lastIndexOf('.');
        if (entensionIndex > 0)
            name = name.substring(0, entensionIndex);

        name = name.replaceAll("(?i)\\s*\\(MP3[_ ]?\\d+K\\)\\s*$", "");
        name = name.replaceAll("(?i)\\s*\\[[^\\]]*\\]\\s*$", "");

        String[] parts = name.split("\\s+-\\s+", 2);
        if (parts.length > 1)
            name = parts[0];

        name = name.replaceAll("(?i)\\s*\\(\\s*from\\s+[^)]*\\)\\s*$", "");

        name = name.replace('_', ' ');

        name = name.trim();

        return name.isBlank() ? null : name;
    }
}

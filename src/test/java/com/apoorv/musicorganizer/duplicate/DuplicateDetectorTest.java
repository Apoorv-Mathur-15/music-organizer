package com.apoorv.musicorganizer.duplicate;

import com.apoorv.musicorganizer.classification.FilenameParser;
import com.apoorv.musicorganizer.classification.TextNormalizer;
import com.apoorv.musicorganizer.model.AudioMetadata;
import com.apoorv.musicorganizer.model.Song;
import com.apoorv.musicorganizer.musicbrainz.MusicBrainzTitleCleaner;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

public class DuplicateDetectorTest {

    @Test
    void shouldDetectDuplicateSongs() {
        TextNormalizer  normalizer = new TextNormalizer();
        MusicBrainzTitleCleaner titleCleaner = new MusicBrainzTitleCleaner();
        FilenameParser filenameParser = new FilenameParser();
        DuplicateKeyBuilder keyBuilder = new DuplicateKeyBuilder(normalizer, titleCleaner,  filenameParser);
        DuplicateDetector detector = new DuplicateDetector(keyBuilder);

        Song firstSong = new Song(Path.of("D:/Music/Roobaroo.mp3"));
        AudioMetadata firstMetadata = new AudioMetadata("Roobaroo", "A.R. Rahman, Naresh Iyer", null, null);

        firstSong.setMetadata(firstMetadata);

        // Second song
        Song secondSong = new Song(Path.of("D:/Music/Roobaroo Copy.mp3"));

        AudioMetadata secondMetadata = new AudioMetadata("Roobaroo", "A.R. Rahman, Naresh Iyer", null, null);


        secondSong.setMetadata(secondMetadata);
        secondSong.setMetadata(secondMetadata);

        // First occurrence should be original
        DuplicateResult firstResult =
                detector.check(firstSong);

        assertFalse(
                firstResult.duplicate()
        );

        // Second occurrence should be duplicate
        DuplicateResult secondResult =
                detector.check(secondSong);

        assertTrue(
                secondResult.duplicate()
        );

        assertEquals(
                firstSong.getFilePath(),
                secondResult.originalFile()
        );
    }
}
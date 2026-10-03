package com.apoorv.musicorganizer.csv;

import com.apoorv.musicorganizer.discogs.DiscogsClassifier;
import com.apoorv.musicorganizer.model.*;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ClassificationCsvReclassifierTest {

    @Test
    void shouldReclassifyUnknownSongUsingDiscogs() {
        ClassificationCsvReader csvReader = mock(ClassificationCsvReader.class);
        DiscogsClassifier discogsClassifier = mock(DiscogsClassifier.class);
        Song song = new Song(Path.of("D:/Music/Nazar Ke Samne.mp3"));
        song.setMetadata(new AudioMetadata("Nazar Ke Samne", "Kumar Sanu", null, 300.0));

        when(csvReader.readUnknownSongs()).thenReturn(List.of(song));
        ClassificationResult discogsResult = new ClassificationResult(ClassificationCategory.MOVIE, "Aashiqui", ClassificationConfidence.MEDIUM, ClassificationSource.DISCOGS);
        when(discogsClassifier.classify(song)).thenReturn(discogsResult);

        ClassificationCsvReclassifier reclassifier = new ClassificationCsvReclassifier(csvReader, discogsClassifier);
        List<Song> resultSongs = reclassifier.reclassifyUnknownSongs();

        assertEquals(1, resultSongs.size());

        Song resultSong = resultSongs.get(0);

        assertNotNull(resultSong.getClassification());
        assertEquals(ClassificationCategory.MOVIE, resultSong.getClassification().category());
        assertEquals("Aashiqui", resultSong.getClassification().targetName());
        assertEquals(ClassificationConfidence.MEDIUM, resultSong.getClassification().confidence());
        assertEquals(ClassificationSource.DISCOGS, resultSong.getClassification().source());
        verify(discogsClassifier).classify(song);
    }

    @Test
    void shouldKeepUnknownWhenDiscogsCannotClassifySong() {
        ClassificationCsvReader csvReader = mock(ClassificationCsvReader.class);
        DiscogsClassifier discogsClassifier = mock(DiscogsClassifier.class);
        Song song = new Song(Path.of("D:/Music/Unknown Song.mp3"));
        song.setMetadata(new AudioMetadata("Unknown Song", "Unknown Artist", null, 200.0));

        when(csvReader.readUnknownSongs()).thenReturn(List.of(song));
        when(discogsClassifier.classify(song)).thenReturn(null);

        ClassificationCsvReclassifier reclassifier = new ClassificationCsvReclassifier(csvReader, discogsClassifier);
        List<Song> resultSongs = reclassifier.reclassifyUnknownSongs();

        assertEquals(1, resultSongs.size());
        assertNull(resultSongs.get(0).getClassification());
        verify(discogsClassifier).classify(song);
    }
}
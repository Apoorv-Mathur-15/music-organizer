package com.apoorv.musicorganizer.classification;

import com.apoorv.musicorganizer.discogs.DiscogsClassifier;
import com.apoorv.musicorganizer.model.*;
import com.apoorv.musicorganizer.musicbrainz.MusicBrainzClient;
import com.apoorv.musicorganizer.musicbrainz.MusicBrainzTitleCleaner;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class MusicClassifierTest {

    private MusicClassifier classifier;
    @Mock
    private DiscogsClassifier discogsClassifier;
    @Mock
    private MusicBrainzClient musicBrainzClient;

    @BeforeEach
    void setUp() {
        KnownMappings  knownMappings = mock(KnownMappings.class);
        when(knownMappings.getKnownMovies()).thenReturn(java.util.List.of("Aag"));
        //when(knownMappings.getKnownArtists()).thenReturn(java.util.List.of());

        TextNormalizer  normalizer = new TextNormalizer();
        MusicBrainzTitleCleaner  musicBrainzTitleCleaner = mock(MusicBrainzTitleCleaner.class);
        FilenameParser filenameParser = new FilenameParser();

        classifier = new MusicClassifier(knownMappings, normalizer, musicBrainzClient, musicBrainzTitleCleaner, filenameParser,  discogsClassifier);

    }
    @Test
    void shouldMatchAagAsMovie() {

        Song song = new Song(
                Path.of("D:/Music/Aag Daman Main Lag Jaye Gi.mp3")
        );

        ClassificationResult result = classifier.classify(song);

        assertEquals(ClassificationCategory.MOVIE, result.category());
        assertEquals("Aag", result.targetName());
    }
    @Test
    void shouldNotMatchAagInsideBhaag() {

        Song song = new Song(
                Path.of("D:/Music/Bhaag Milkha Bhaag.mp3")
        );

        ClassificationResult result = classifier.classify(song);

        assertNotEquals("Aag", result.targetName());
    }
    @Test
    void shouldNotMatchAagInsideSaagar() {

        Song song = new Song(
                Path.of("D:/Music/Saagar.mp3")
        );

        ClassificationResult result = classifier.classify(song);

        assertNotEquals("Aag", result.targetName());
    }
    @Test
    void shouldNotMatchAagInsideDjRaag() {

        Song song = new Song(
                Path.of("D:/Music/Jeene_Laga_Hoon_-_(www.DjRaag.Net).mp3")
        );

        ClassificationResult result = classifier.classify(song);

        assertNotEquals("Aag", result.targetName());
    }

    @Test
    void shouldUseDiscogsWhenMusicBrainzDoesNotClassifySong() {
        Song song = new Song(Path.of("Nazar Ke Samne.mp3"));
        song.setMetadata(new AudioMetadata("Nazar Ke Samne", "Kumar Sanu", null, 300.0));
        when(musicBrainzClient.searchRecording("Nazar Ke Samne", "Kumar Sanu")).thenReturn(null);
        ClassificationResult discogsResult = new ClassificationResult(ClassificationCategory.MOVIE, "Aashiqui", ClassificationConfidence.MEDIUM, ClassificationSource.DISCOGS);
        when(discogsClassifier.classify(song)).thenReturn(discogsResult);
        ClassificationResult result = classifier.classify(song);
        assertNotNull(result);
        assertEquals(ClassificationCategory.MOVIE, result.category());
        assertEquals("Aashiqui", result.targetName());
        assertEquals(ClassificationConfidence.MEDIUM, result.confidence());
        assertEquals(ClassificationSource.DISCOGS, result.source());

        verify(discogsClassifier).classify(song);
    }
}

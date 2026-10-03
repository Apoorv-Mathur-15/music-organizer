package com.apoorv.musicorganizer.discogs;

import com.apoorv.musicorganizer.model.*;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class DiscogsClassifierTest {

    @Test
    void shouldClassifyMovieFromSoundtrackRelease() {
        DiscogsClient discogsClient = mock(DiscogsClient.class);
        DiscogsSearchResult result = new DiscogsSearchResult(
                12345L,
                "release",
                "Aashiqui (Original Motion Picture Soundtrack)",
                "India",
                1990,
                List.of("Album"),
                List.of("T-Series"),
                List.of("Pop"),
                List.of("Bollywood"),
                "https://api.discogs.com/releases/12345");
        when(discogsClient.search("Nazar Ke Samne", "Kumar Sanu")).thenReturn(new DiscogsSearchResponse(List.of(result)));

        DiscogsReleaseResponse release = new DiscogsReleaseResponse(12345L,
                "Aashiqui (Original Motion Picture Soundtrack)",
                List.of(
                        new DiscogsReleaseArtist("Various")
                ),
                List.of("Pop"),
                List.of("Soundtrack", "Bollywood"),
                List.of(
                        new DiscogsTrack(
                                "A1",
                                "Nazar Ke Samne",
                                "05:40"
                        )
                )
        );
        when(discogsClient.getRelease(12345L)).thenReturn(release);

        DiscogsClassifier  classifier = new DiscogsClassifier(discogsClient);
        Song song = new Song(Path.of("Nazar Ke Samne.mp3"));

        song.setMetadata(new AudioMetadata("Nazar Ke Samne", "Kumar Sanu", null, 300.0));

        var classification = classifier.classify(song);
        assertNotNull(classification);
        assertEquals(ClassificationCategory.MOVIE, classification.category());
        assertEquals("Aashiqui", classification.targetName());
        assertEquals(ClassificationConfidence.MEDIUM, classification.confidence());
        assertEquals(ClassificationSource.DISCOGS, classification.source());

        verify(discogsClient).search("Nazar Ke Samne", "Kumar Sanu");
        verify(discogsClient).getRelease(12345L);
    }

    @Test
    void shouldReturnNullForNormalRelease() {
        DiscogsClient discogsClient = mock(DiscogsClient.class);
        DiscogsSearchResult result = new DiscogsSearchResult(
                12345L,
                "release",
                "Aahatein",
                "India",
                2007,
                List.of("Album"),
                List.of("Sony Music"),
                List.of("Rock"),
                List.of("Alternative Rock"),
                "https://api.discogs.com/releases/12345");

        when(discogsClient.search("Aahatein", "Agnee")).thenReturn(new DiscogsSearchResponse(List.of(result)));

        DiscogsClassifier classifier = new DiscogsClassifier(discogsClient);
        Song song = new Song(Path.of("Aahatein.mp3"));
        song.setMetadata(new AudioMetadata("Aahatein", "Agnee", "Aahatein", 217.8));
        var classification = classifier.classify(song);
        assertNull(classification);

        verify(discogsClient, never()).getRelease(anyLong());
    }

    @Test
    void shouldIgnoreArtistResult() {
        DiscogsClient discogsClient = mock(DiscogsClient.class);
        DiscogsSearchResult result = new DiscogsSearchResult(
                12345L,
                "artist",
                "Agnee",
                "India",
                null,
                null,
                null,
                null,
                null,
                "https://api.discogs.com/artists/12345");

        when(discogsClient.search("Aahatein", "Agnee")).thenReturn(new DiscogsSearchResponse(List.of(result)));
        DiscogsClassifier classifier = new DiscogsClassifier(discogsClient);
        Song song = new Song(Path.of("Aahatein.mp3"));
        song.setMetadata(new AudioMetadata("Aahatein", "Agnee", null, 217.8));
        assertNull(classifier.classify(song));

        verify(discogsClient, never()).getRelease(anyLong());
    }

    @Test
    void shouldReturnNullForEmptyResults() {
        DiscogsClient discogsClient = mock(DiscogsClient.class);
        when(discogsClient.search("Aahatein", "Agnee")).thenReturn(new DiscogsSearchResponse(List.of()));
        DiscogsClassifier classifier = new DiscogsClassifier(discogsClient);
        Song song = new Song(Path.of("Aahatein.mp3"));
        song.setMetadata(new AudioMetadata("Aahatein", "Agnee", null, 217.8));
        assertNull(classifier.classify(song));
    }

    @Test
    void shouldReturnNullWhenDiscogsResponseIsNull() {
        DiscogsClient discogsClient = mock(DiscogsClient.class);
        when(discogsClient.search("Aahatein", "Agnee")).thenReturn(null);
        DiscogsClassifier classifier = new DiscogsClassifier(discogsClient);
        Song song = new Song(Path.of("Aahatein.mp3"));
        song.setMetadata(new AudioMetadata("Aahatein", "Agnee", null, 217.8));
        assertNull(classifier.classify(song));
    }

    @Test
    void shouldExtractMovieNameFromOriginalSoundtrackSuffix() {
        DiscogsClient discogsClient = mock(DiscogsClient.class);
        DiscogsSearchResult result = new DiscogsSearchResult(
                12345L,
                "release",
                "Aashiqui (Original Soundtrack)",
                "India",
                1990,
                List.of("Album"),
                List.of("T-Series"),
                List.of("Pop"),
                List.of("Bollywood"),
                "https://api.discogs.com/releases/12345");
        when(discogsClient.search("Nazar Ke Samne", "Kumar Sanu")).thenReturn(new DiscogsSearchResponse(List.of(result)));
        DiscogsReleaseResponse release =
                new DiscogsReleaseResponse(
                        12345L,
                        "Aashiqui (Original Soundtrack)",
                        List.of(
                                new DiscogsReleaseArtist("Various")
                        ),
                        List.of("Pop"),
                        List.of("Soundtrack"),
                        List.of(
                                new DiscogsTrack(
                                        "A1",
                                        "Nazar Ke Samne",
                                        "05:40"
                                )
                        )
                );

        when(
                discogsClient.getRelease(12345L)
        ).thenReturn(release);
        DiscogsClassifier classifier = new DiscogsClassifier(discogsClient);
        Song song = new Song(Path.of("Nazar Ke Samne.mp3"));
        song.setMetadata(new AudioMetadata("Nazar Ke Samne", "Kumar Sanu", null, 300.0));
        var classification = classifier.classify(song);
        assertNotNull(classification);
        assertEquals("Aashiqui", classification.targetName());
    }

    @Test
    void shouldReturnNullWhenSoundtrackReleaseDoesNotContainSong() {

        DiscogsClient discogsClient = mock(DiscogsClient.class);
        DiscogsSearchResult result =
                new DiscogsSearchResult(
                        12345L,
                        "release",
                        "Aashiqui (Original Motion Picture Soundtrack)",
                        "India",
                        1990,
                        List.of("Album"),
                        List.of("T-Series"),
                        List.of("Pop"),
                        List.of("Soundtrack", "Bollywood"),
                        "https://api.discogs.com/releases/12345"
                );

        when(discogsClient.search("Nazar Ke Samne", "Kumar Sanu")).thenReturn(new DiscogsSearchResponse(List.of(result)));

        DiscogsReleaseResponse release =
                new DiscogsReleaseResponse(
                        12345L,
                        "Aashiqui (Original Motion Picture Soundtrack)",
                        List.of(
                                new DiscogsReleaseArtist("Various")
                        ),
                        List.of("Pop"),
                        List.of("Soundtrack", "Bollywood"),
                        List.of(
                                new DiscogsTrack(
                                        "A1",
                                        "Pehla Nasha",
                                        "04:50"
                                )
                        )
                );

        when(discogsClient.getRelease(12345L)).thenReturn(release);
        DiscogsClassifier classifier = new DiscogsClassifier(discogsClient);
        Song song = new Song(Path.of("Nazar Ke Samne.mp3"));
        song.setMetadata(new AudioMetadata("Nazar Ke Samne", "Kumar Sanu", null, 300.0));

        ClassificationResult classification = classifier.classify(song);
        assertNull(classification);

        verify(discogsClient).getRelease(12345L);
    }

    @Test
    void shouldReturnNullWhenReleaseDetailsAreUnavailable() {

        DiscogsClient discogsClient = mock(DiscogsClient.class);
        DiscogsSearchResult result =
                new DiscogsSearchResult(
                        12345L,
                        "release",
                        "Aashiqui (Original Motion Picture Soundtrack)",
                        "India",
                        1990,
                        List.of("Album"),
                        List.of("T-Series"),
                        List.of("Pop"),
                        List.of("Soundtrack"),
                        "https://api.discogs.com/releases/12345"
                );
        when(discogsClient.search("Nazar Ke Samne", "Kumar Sanu")).thenReturn(new DiscogsSearchResponse(List.of(result)));
        when(discogsClient.getRelease(12345L)).thenReturn(null);

        DiscogsClassifier classifier = new DiscogsClassifier(discogsClient);
        Song song = new Song(Path.of("Nazar Ke Samne.mp3"));
        song.setMetadata(new AudioMetadata("Nazar Ke Samne", "Kumar Sanu", null, 300.0));

        assertNull(classifier.classify(song));
    }

}

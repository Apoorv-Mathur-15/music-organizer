package com.apoorv.musicorganizer.duplicate;

import com.apoorv.musicorganizer.classification.FilenameParser;
import com.apoorv.musicorganizer.classification.TextNormalizer;
import com.apoorv.musicorganizer.model.*;
import com.apoorv.musicorganizer.musicbrainz.MusicBrainzTitleCleaner;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class DuplicateKeyBuilderTest {

    private DuplicateKeyBuilder createKeyBuilder() {
        TextNormalizer normalizer = new TextNormalizer();
        MusicBrainzTitleCleaner titleCleaner = new MusicBrainzTitleCleaner();
        FilenameParser filenameParser = new FilenameParser();

        return new DuplicateKeyBuilder( normalizer, titleCleaner, filenameParser );
    }

    @Test
    void shouldBuildTitleArtistKeyForDifferentTitleFormatting() {

        DuplicateKeyBuilder keyBuilder = createKeyBuilder();

        Song song = new Song(Path.of("D:/Music/song.mp3"));

        AudioMetadata metadata = new AudioMetadata( "AANKHON   MEIN   TERI", "K.K", null, null );

        song.setMetadata(metadata);

        List<String> keys = keyBuilder.buildKeys(song);

        assertTrue( keys.contains("TITLE_ARTIST|aankhon mein teri|k.k") );
    }

    @Test
    void shouldRemoveKnownTitleSuffix() {

        DuplicateKeyBuilder keyBuilder = createKeyBuilder();

        Song song = new Song(Path.of("D:/Music/song.mp3"));

        AudioMetadata metadata = new AudioMetadata( "Aankhon Mein Teri - YouTube", "K.K", null, null );

        song.setMetadata(metadata);

        List<String> keys = keyBuilder.buildKeys(song);

        assertTrue( keys.contains("TITLE_ARTIST|aankhon mein teri|k.k") );
    }

    @Test
    void shouldReturnEmptyListWhenArtistIsMissing() {

        DuplicateKeyBuilder keyBuilder = createKeyBuilder();

        Song song = new Song(Path.of("D:/Music/song.mp3"));

        AudioMetadata metadata = new AudioMetadata( "Aankhon Mein Teri", null, null, null );

        song.setMetadata(metadata);

        List<String> keys = keyBuilder.buildKeys(song);

        assertTrue(keys.isEmpty());
    }

    @Test
    void shouldBuildTitleArtistKeyFromFilenameWhenMetadataIsMissing() {

        DuplicateKeyBuilder keyBuilder = createKeyBuilder();

        Song song = new Song( Path.of( "D:/Music/AARTI - AAPNE YAAD DILAYA TO MUJHE - RAFI & LATA.mp3" ) );

        AudioMetadata metadata = new AudioMetadata( null, null, null, null );

        song.setMetadata(metadata);

        List<String> keys = keyBuilder.buildKeys(song);

        assertTrue( keys.contains( "TITLE_ARTIST|aapne yaad dilaya to mujhe|rafi & lata" ) );
    }

    @Test
    void shouldNotBuildKeysWhenOnlyTitleIsAvailable() {

        DuplicateKeyBuilder keyBuilder = createKeyBuilder();

        Song song = new Song( Path.of("D:/Music/Aankhon Mein Teri.mp3") );

        AudioMetadata metadata = new AudioMetadata( "Aankhon Mein Teri", null, null, null );

        song.setMetadata(metadata);

        List<String> keys = keyBuilder.buildKeys(song);

        assertTrue(keys.isEmpty());
    }

    @Test
    void shouldBuildTitleMovieKeyForMovieClassification() {

        DuplicateKeyBuilder keyBuilder = createKeyBuilder();

        Song song = new Song( Path.of( "D:/Music/Apna Bana Le - Bhediya.mp3" ) );

        AudioMetadata metadata = new AudioMetadata( null, null, null, null );

        song.setMetadata(metadata);

        ClassificationResult classification = new ClassificationResult( ClassificationCategory.MOVIE, "Bhediya", ClassificationConfidence.HIGH, ClassificationSource.FILENAME );

        song.setClassification(classification);

        List<String> keys = keyBuilder.buildKeys(song);

        assertTrue( keys.contains( "TITLE_MOVIE|apna bana le|bhediya" ) );
    }

    @Test
    void shouldNotBuildTitleMovieKeyForNonMovieClassification() {

        DuplicateKeyBuilder keyBuilder = createKeyBuilder();

        Song song = new Song( Path.of( "D:/Music/Apna Bana Le - Bhediya.mp3" ) );

        AudioMetadata metadata = new AudioMetadata( null, null, null, null );

        song.setMetadata(metadata);

        ClassificationResult classification = new ClassificationResult( ClassificationCategory.ARTIST, "Arijit Singh", ClassificationConfidence.HIGH, ClassificationSource.METADATA );

        song.setClassification(classification);

        List<String> keys = keyBuilder.buildKeys(song);

        assertTrue( keys.stream() .noneMatch(key -> key.startsWith("TITLE_MOVIE|")) );
    }

    @Test
    void shouldBuildBothTitleArtistAndTitleMovieKeys() {

        DuplicateKeyBuilder keyBuilder = createKeyBuilder();

        Song song = new Song( Path.of( "D:/Music/Apna Bana Le - Bhediya - Arijit Singh.mp3" ) );

        AudioMetadata metadata = new AudioMetadata( "Apna Bana Le", "Arijit Singh", null, null );

        song.setMetadata(metadata);

        ClassificationResult classification = new ClassificationResult( ClassificationCategory.MOVIE, "Bhediya", ClassificationConfidence.HIGH, ClassificationSource.FILENAME );

        song.setClassification(classification);

        List<String> keys = keyBuilder.buildKeys(song);

        assertTrue( keys.contains( "TITLE_ARTIST|apna bana le|arijit singh" ) );

        assertTrue( keys.contains( "TITLE_MOVIE|apna bana le|bhediya" ) );
    }
}

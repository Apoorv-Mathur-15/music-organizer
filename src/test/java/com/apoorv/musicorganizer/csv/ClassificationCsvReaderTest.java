package com.apoorv.musicorganizer.csv;

import com.apoorv.musicorganizer.config.MusicOrganizerProperties;
import com.apoorv.musicorganizer.model.ClassificationCategory;
import com.apoorv.musicorganizer.model.ClassificationConfidence;
import com.apoorv.musicorganizer.model.ClassificationSource;
import com.apoorv.musicorganizer.model.Song;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ClassificationCsvReaderTest {
    @Test
    void shouldReadUnknownSongsFromCsv() throws Exception {

        Path tempCsv = Files.createTempFile("classification-test", ".csv");
        try {
            String csv =
                    "file_path,file_name,title,artist,album,duration,category,target,confidence,source,duplicate,duplicate_of\n"
                            + "\"D:/Music/Aadat.mp3\",\"Aadat.mp3\",\"Aadat\",\"Atif Aslam\",\"Kalyug\",278.5,\"UNKNOWN\",\"\",\"LOW\",\"UNKNOWN\",\"false\",\"\"\n"
                            + "\"D:/Music/Roobaroo.mp3\",\"Roobaroo.mp3\",\"Roobaroo\",\"A.R. Rahman\",\"Rang De Basanti\",284.5,\"MOVIE\",\"Rang De Basanti\",\"HIGH\",\"MUSICBRAINZ\",\"false\",\"\"\n";
            Files.writeString(tempCsv, csv);
            MusicOrganizerProperties properties = new MusicOrganizerProperties();
            properties.setCsvFile(tempCsv);
            ClassificationCsvReader reader = new ClassificationCsvReader(properties);
            List<Song> songs = reader.readUnknownSongs();
            assertEquals(1, songs.size());
            Song song = songs.get(0);
            assertEquals(Path.of("D:/Music/Aadat.mp3"), song.getFilePath());
            assertNotNull(song.getMetadata());
            assertEquals("Aadat", song.getMetadata().title());
            assertEquals("Atif Aslam", song.getMetadata().artist());
            assertEquals("Kalyug", song.getMetadata().album());
            assertEquals(278.5, song.getMetadata().duration());
        } finally {
            Files.deleteIfExists(tempCsv);
        }
    }

    @Test
    void shouldReadAllSongsAndPreserveExistingClassification()
            throws Exception {

        Path tempCsv =
                Files.createTempFile(
                        "classification-all-test",
                        ".csv"
                );

        try {
            String csv =
                    "file_path,file_name,title,artist,album,duration,category,target,confidence,source,duplicate,duplicate_of\n"
                            + "\"D:/Music/Aadat.mp3\",\"Aadat.mp3\",\"Aadat\",\"Atif Aslam\",\"Kalyug\",278.5,\"UNKNOWN\",\"\",\"LOW\",\"UNKNOWN\",\"false\",\"\"\n"
                            + "\"D:/Music/Roobaroo.mp3\",\"Roobaroo.mp3\",\"Roobaroo\",\"A.R. Rahman\",\"Rang De Basanti\",284.5,\"MOVIE\",\"Rang De Basanti\",\"HIGH\",\"MUSICBRAINZ\",\"false\",\"\"\n";
            Files.writeString(tempCsv, csv);
            MusicOrganizerProperties properties = new MusicOrganizerProperties();
            properties.setCsvFile(tempCsv);
            ClassificationCsvReader reader = new ClassificationCsvReader(properties);
            List<Song> songs = reader.readAllSongs();
            assertEquals(2, songs.size());
            Song unknownSong = songs.get(0);
            assertEquals(ClassificationCategory.UNKNOWN, unknownSong.getClassification().category());
            Song movieSong = songs.get(1);
            assertEquals(ClassificationCategory.MOVIE, movieSong.getClassification().category());
            assertEquals("Rang De Basanti", movieSong.getClassification().targetName());
            assertEquals(ClassificationConfidence.HIGH, movieSong.getClassification().confidence());
            assertEquals(ClassificationSource.MUSICBRAINZ, movieSong.getClassification().source());
        } finally {
            Files.deleteIfExists(tempCsv);
        }
    }
}

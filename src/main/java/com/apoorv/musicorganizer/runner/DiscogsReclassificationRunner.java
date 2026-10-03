package com.apoorv.musicorganizer.runner;

import com.apoorv.musicorganizer.config.MusicOrganizerProperties;
import com.apoorv.musicorganizer.csv.ClassificationCsvReader;
import com.apoorv.musicorganizer.csv.ClassificationCsvWriter;
import com.apoorv.musicorganizer.discogs.DiscogsClassifier;
import com.apoorv.musicorganizer.model.ClassificationResult;
import com.apoorv.musicorganizer.model.Song;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.List;

@Component
@Profile("discogs-reclassification")
public class DiscogsReclassificationRunner implements CommandLineRunner {
    private static final int TEST_LIMIT = 10;

    private final ClassificationCsvReader csvReader;
    private final ClassificationCsvWriter csvWriter;
    private final DiscogsClassifier discogsClassifier;
    private final MusicOrganizerProperties properties;

    public DiscogsReclassificationRunner(ClassificationCsvReader csvReader, ClassificationCsvWriter csvWriter, DiscogsClassifier discogsClassifier, MusicOrganizerProperties properties) {
        this.csvReader = csvReader;
        this.csvWriter = csvWriter;
        this.discogsClassifier = discogsClassifier;
        this.properties = properties;
    }

    @Override
    public void run(String... args) throws Exception {
        System.out.println();
        System.out.println("======================================");
        System.out.println(" Discogs Reclassification - DRY RUN");
        System.out.println("======================================");

        List<Song> allSongs = csvReader.readAllSongs();
        List<Song> unknownSongs = csvReader.readUnknownSongs();

        System.out.println("Total CSV records : " + allSongs.size());
        System.out.println("UNKNOWN records   : " + unknownSongs.size());
        System.out.println("Test limit        : " + TEST_LIMIT);
        System.out.println();

        int processed = 0, classified = 0;
        List<Song> processedSongs = new java.util.ArrayList<>();

        for (Song song : unknownSongs) {
            if (processed >= TEST_LIMIT) {
                break;
            }
            processed++;
            processedSongs.add(song);
            System.out.println("[" + processed + "/" + TEST_LIMIT + "] " + song.getFileName());

            ClassificationResult result = discogsClassifier.classify(song);
            if (result != null) {
                song.setClassification(result);
                classified++;
                System.out.println("    -> " + result.category() + " | " + result.targetName() + " | " + result.confidence() + " | " + result.source());
            } else
                System.out.println("    -> No Discogs classification");
        }

        Path originalCsv = properties.getCsvFile();

        Path outputCsv = originalCsv.resolveSibling("classification_discogs_test.csv");

        csvWriter.writeReclassified(allSongs, processedSongs, outputCsv);

        System.out.println();
        System.out.println("======================================");
        System.out.println(" Dry Run Complete");
        System.out.println("======================================");
        System.out.println("Processed          : " + processed);
        System.out.println("Discogs classified : " + classified);
        System.out.println("No classification  : " + (processed - classified));
        System.out.println("Output records     : " + allSongs.size());
        System.out.println("Output file        : " + outputCsv);
        System.out.println();
        System.out.println("Original classification.csv was NOT modified.");
    }
}

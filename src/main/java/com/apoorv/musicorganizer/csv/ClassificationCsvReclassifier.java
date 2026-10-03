package com.apoorv.musicorganizer.csv;

import com.apoorv.musicorganizer.discogs.DiscogsClassifier;
import com.apoorv.musicorganizer.model.ClassificationResult;
import com.apoorv.musicorganizer.model.ClassificationSource;
import com.apoorv.musicorganizer.model.Song;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ClassificationCsvReclassifier {
    private final ClassificationCsvReader csvReader;
    private final DiscogsClassifier discogsClassifier;

    public ClassificationCsvReclassifier(ClassificationCsvReader csvReader, DiscogsClassifier discogsClassifier) {
        this.csvReader = csvReader;
        this.discogsClassifier = discogsClassifier;
    }

    public List<Song> reclassifyUnknownSongs() {
        List<Song> unknownSongs = csvReader.readUnknownSongs();
        System.out.println("Number of unknown songs found: " + unknownSongs.size());

        int processed = 0, classified = 0;
        for (Song song : unknownSongs) {
            processed++;
            System.out.println("Reclassifying with Discogs: " + processed + "/" + unknownSongs.size() + ": " + song.getFileName());
            ClassificationResult result = discogsClassifier.classify(song);
            if (result != null && result.source() == ClassificationSource.DISCOGS) {
                song.setClassification(result);
                classified++;
                System.out.println("  → " + result.category() + " | " + result.targetName() + " | " + result.confidence() + " | " + result.source());
            } else
                System.out.println("  → No Discogs classification");
        }
        System.out.println();
        System.out.println("Discogs reclassification complete.");
        System.out.println("Processed : " + processed);
        System.out.println("Classified: " + classified);
        System.out.println("Remaining : " + (processed - classified));
        return unknownSongs;
    }
}

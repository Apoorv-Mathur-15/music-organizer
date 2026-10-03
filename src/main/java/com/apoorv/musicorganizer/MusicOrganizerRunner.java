package com.apoorv.musicorganizer;

import com.apoorv.musicorganizer.classification.MusicClassifier;
import com.apoorv.musicorganizer.config.MusicOrganizerProperties;
import com.apoorv.musicorganizer.csv.ClassificationCsvWriter;
import com.apoorv.musicorganizer.duplicate.DuplicateDetector;
import com.apoorv.musicorganizer.duplicate.DuplicateResult;
import com.apoorv.musicorganizer.metadata.FFprobeMetadataReader;
import com.apoorv.musicorganizer.model.*;
import com.apoorv.musicorganizer.scanner.AudioFileScanner;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
@Profile("!test & !discogs-reclassification")
public class MusicOrganizerRunner implements CommandLineRunner {

    private final MusicOrganizerProperties properties;
    private final AudioFileScanner scanner;
    private final FFprobeMetadataReader metadataReader;
    private final MusicClassifier musicClassifier;
    private final ClassificationCsvWriter csvWriter;
    private final DuplicateDetector duplicateDetector;

    public MusicOrganizerRunner(MusicOrganizerProperties properties, AudioFileScanner scanner, FFprobeMetadataReader metadataReader, MusicClassifier musicClassifier, ClassificationCsvWriter csvWriter, DuplicateDetector duplicateDetector) {
        this.properties = properties;
        this.scanner = scanner;
        this.metadataReader = metadataReader;
        this.musicClassifier = musicClassifier;
        this.csvWriter = csvWriter;
        this.duplicateDetector = duplicateDetector;
    }

    @Override
    public void run(String... args) {
        System.out.println("========================================");
        System.out.println("       MUSIC ORGANIZER STARTED");
        System.out.println("========================================");

        System.out.println("Source      : " + properties.getSourceFolder());
        System.out.println("Output      : " + properties.getOutputFolder());
        System.out.println("CSV         : " + properties.getCsvFile());
        System.out.println("Move files  : " + properties.isMoveFiles());
        System.out.println("Use CSV     : " + properties.isUseExistingCsv());

        List<Song> songs = scanner.scan(properties.getSourceFolder());
        System.out.println();
        System.out.print("Found " + songs.size() + " audio files.");
        System.out.println();

        duplicateDetector.clear();

        int processedCount = 0;
        int failedCount = 0;
        int duplicateCount = 0;

        Map<ClassificationCategory, Integer> categoryCounts = new EnumMap<>(ClassificationCategory.class);
        Map<ClassificationConfidence, Integer> confidenceCounts = new EnumMap<>(ClassificationConfidence.class);
        Map<ClassificationSource, Integer> sourceCounts = new EnumMap<>(ClassificationSource.class);


        for (int i = 0; i < songs.size(); i++) {
            Song song = songs.get(i);
            System.out.println("[" + (i + 1) + "/" + songs.size() + "] " + song.getFileName());

            try {
                //Read Metadata
                AudioMetadata metadata = metadataReader.read(song.getFilePath());
                song.setMetadata(metadata);

                //Classify Song
                ClassificationResult classification = musicClassifier.classify(song);
                song.setClassification(classification);

                //Detect logical duplicate
                DuplicateResult duplicateResult = duplicateDetector.check(song);
                song.setDuplicate(duplicateResult.duplicate());
                song.setDuplicateOf(duplicateResult.duplicate() ? duplicateResult.originalFile() : null);

                if (duplicateResult.duplicate()) {
                    duplicateCount++;
                    System.out.println("    -> DUPLICATE of: " + duplicateResult.originalFile());
                }
                System.out.println("Belongs to: " + song.getClassification().category());
                //Update counters
                categoryCounts.merge(classification.category(), 1, Integer::sum);
                confidenceCounts.merge(classification.confidence(), 1, Integer::sum);
                sourceCounts.merge(classification.source(), 1, Integer::sum);

                processedCount++;
            } catch (Exception e) {
                failedCount++;
                System.err.println("    -> FAILED: " + e.getMessage());
            }
        }
        //Write CSV
        csvWriter.write(songs);

        //Final Summary
        System.out.println();
        System.out.println("========================================");
        System.out.println("        MUSIC ORGANIZER SUMMARY");
        System.out.println("========================================");

        System.out.println();
        System.out.println("Processing");
        System.out.println("----------------------------------------");
        System.out.println("Files found         : " + songs.size());
        System.out.println("Processed successfully: " + processedCount);
        System.out.println("Processing failures : " + failedCount);

        System.out.println();
        System.out.println("Classification");
        System.out.println("----------------------------------------");
        System.out.println(
                "MOVIE               : "
                        + categoryCounts.getOrDefault(
                        com.apoorv.musicorganizer.model.ClassificationCategory.MOVIE,
                        0
                )
        );
        System.out.println(
                "ARTIST              : "
                        + categoryCounts.getOrDefault(
                        com.apoorv.musicorganizer.model.ClassificationCategory.ARTIST,
                        0
                )
        );
        System.out.println(
                "UNKNOWN             : "
                        + categoryCounts.getOrDefault(
                        com.apoorv.musicorganizer.model.ClassificationCategory.UNKNOWN,
                        0
                )
        );

        System.out.println();
        System.out.println("Confidence");
        System.out.println("----------------------------------------");
        System.out.println(
                "HIGH                : "
                        + confidenceCounts.getOrDefault(
                        ClassificationConfidence.HIGH,
                        0
                )
        );
        System.out.println(
                "MEDIUM              : "
                        + confidenceCounts.getOrDefault(
                        ClassificationConfidence.MEDIUM,
                        0
                )
        );
        System.out.println(
                "LOW                 : "
                        + confidenceCounts.getOrDefault(
                        ClassificationConfidence.LOW,
                        0
                )
        );

        System.out.println();
        System.out.println("Classification Source");
        System.out.println("----------------------------------------");
        System.out.println(
                "FILENAME            : "
                        + sourceCounts.getOrDefault(
                        ClassificationSource.FILENAME,
                        0
                )
        );
        System.out.println(
                "METADATA            : "
                        + sourceCounts.getOrDefault(
                        ClassificationSource.METADATA,
                        0
                )
        );
        System.out.println(
                "MUSICBRAINZ         : "
                        + sourceCounts.getOrDefault(
                        ClassificationSource.MUSICBRAINZ,
                        0
                )
        );
        System.out.println(
                "ACOUSTID            : "
                        + sourceCounts.getOrDefault(
                        ClassificationSource.ACOUSTID,
                        0
                )
        );
        System.out.println(
                "MANUAL              : "
                        + sourceCounts.getOrDefault(
                        ClassificationSource.MANUAL,
                        0
                )
        );
        System.out.println(
                "UNKNOWN             : "
                        + sourceCounts.getOrDefault(
                        ClassificationSource.UNKNOWN,
                        0
                )
        );
        int uniqueLogicalSongs = processedCount - duplicateCount;
        System.out.println();
        System.out.println("Duplicates");
        System.out.println("----------------------------------------");
        System.out.println("Duplicate files     : " + duplicateCount);
        System.out.println("Unique logical songs: " + uniqueLogicalSongs);

        System.out.println();
        System.out.println("CSV");
        System.out.println("----------------------------------------");
        System.out.println("CSV file            : " + properties.getCsvFile());

        System.out.println();
        System.out.println("Move files          : " + properties.isMoveFiles());

        System.out.println();
        System.out.println("========================================");
        System.out.println("       MUSIC ORGANIZER FINISHED");
        System.out.println("========================================");
    }
}

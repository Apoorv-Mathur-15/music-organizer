package com.apoorv.musicorganizer.classification;

import com.apoorv.musicorganizer.discogs.DiscogsClassifier;
import com.apoorv.musicorganizer.model.*;
import com.apoorv.musicorganizer.musicbrainz.*;
import org.springframework.stereotype.Component;

@Component
public class MusicClassifier {

    private final KnownMappings knownMappings;
    private final TextNormalizer normalizer;
    private final MusicBrainzClient musicBrainzClient;
    private final MusicBrainzTitleCleaner musicBrainzTitleCleaner;
    private final FilenameParser filenameParser;
    private final DiscogsClassifier discogsClassifier;

    public MusicClassifier(KnownMappings knownMappings, TextNormalizer normalizer, MusicBrainzClient musicBrainzClient, MusicBrainzTitleCleaner musicBrainzTitleCleaner, FilenameParser filenameParser, DiscogsClassifier discogsClassifier) {
        this.knownMappings = knownMappings;
        this.normalizer = normalizer;
        this.musicBrainzClient = musicBrainzClient;
        this.musicBrainzTitleCleaner = musicBrainzTitleCleaner;
        this.filenameParser = filenameParser;
        this.discogsClassifier = discogsClassifier;
    }

    public ClassificationResult classify(Song song) {

        // --------------------------------------------------
        // 1. Check filename against known movies
        // --------------------------------------------------
        String fileName = song.getFileName();
        String movie = findMatchingMovie(fileName);

        if (movie != null) {

            return new ClassificationResult(
                    ClassificationCategory.MOVIE,
                    movie,
                    ClassificationConfidence.HIGH,
                    ClassificationSource.FILENAME
            );
        }

        // --------------------------------------------------
        // 2. Check filename against known artists
        // --------------------------------------------------
        String artist = findMatchingArtist(fileName);

        if (artist != null) {
            return new ClassificationResult(
                    ClassificationCategory.ARTIST,
                    artist,
                    ClassificationConfidence.HIGH,
                    ClassificationSource.FILENAME
            );
        }

        // --------------------------------------------------
        // 3. Check for explicit movie information in filename
        // --------------------------------------------------
        String parsedMovie = filenameParser.extractMovieName(fileName);

        if (parsedMovie != null) {
            return new ClassificationResult(
                    ClassificationCategory.MOVIE,
                    parsedMovie,
                    ClassificationConfidence.HIGH,
                    ClassificationSource.FILENAME
            );
        }
        // --------------------------------------------------
        // 4. Check audio metadata
        // --------------------------------------------------
        AudioMetadata metadata = song.getMetadata();

        if (metadata != null) {
            String album = metadata.album();

            // 4a. Check whether album looks like a movie soundtrack
            if (looksLikeMovieSoundtrack(album)) {
                String movieName = extractMovieNameFromAlbum(album);

                if (movieName != null) {
                    return new ClassificationResult(
                            ClassificationCategory.MOVIE,
                            movieName,
                            ClassificationConfidence.HIGH,
                            ClassificationSource.METADATA
                    );
                }
            }

            // 4b. Check metadata album against known movies
            movie = findMatchingMovie(album);
            if (movie != null) {
                return new ClassificationResult(
                        ClassificationCategory.MOVIE,
                        movie,
                        ClassificationConfidence.HIGH,
                        ClassificationSource.METADATA
                );
            }

            // 4c. Check metadata artist against known artists
            String metadataArtist = metadata.artist();

            artist = findMatchingArtist(metadataArtist);

            if (artist != null) {
                return new ClassificationResult(
                        ClassificationCategory.ARTIST,
                        artist,
                        ClassificationConfidence.HIGH,
                        ClassificationSource.METADATA
                );
            }
        }

        // --------------------------------------------------
        // 5. Metadata Fallback
        // --------------------------------------------------
        String metadataTitle = null;
        String metadataArtist = null;

        if (metadata != null) {
            metadataTitle = metadata.title();
            metadataArtist = metadata.artist();
        }

        // If metadata does not provide title/artist information, try extracting title/artist candidates from the filename.
        if ((metadataTitle == null || metadataTitle.isBlank()) && (metadataArtist == null || metadataArtist.isBlank())) {
            FilenameParser.FilenameInfo filenameInfo = filenameParser.extractTitleArtist(fileName);
            if (filenameInfo != null) {
                metadataTitle = filenameInfo.title();
                metadataArtist = filenameInfo.artist();
            }
        }

        if (metadataTitle != null && !metadataTitle.isBlank()) {
            MusicBrainzSearchResponse response = musicBrainzClient.searchRecording(metadataTitle, metadataArtist);

            ClassificationResult musicBrainzResult = classifyUsingMusicBrainz(song, response);
            if (musicBrainzResult != null)
                return musicBrainzResult;

            String cleanedTitle = musicBrainzTitleCleaner.clean(metadataTitle);
            if (cleanedTitle != null && !cleanedTitle.equals(metadataTitle)) {
                System.out.println("MusicBrainz retry with cleaned title: " + cleanedTitle);
                response = musicBrainzClient.searchRecording(cleanedTitle, metadataArtist);
                musicBrainzResult = classifyUsingMusicBrainz(song, response);
                if (musicBrainzResult != null)
                    return musicBrainzResult;
            }
        }

        // --------------------------------------------------
        // 6. Discogs Fallback
        // --------------------------------------------------
        ClassificationResult discogsResult = discogsClassifier.classify(song);
        if (discogsResult != null)
            return discogsResult;

        // --------------------------------------------------
        // 7. STILL UNKNOWN!!!!!
        // --------------------------------------------------

        return new ClassificationResult(
                ClassificationCategory.UNKNOWN,
                null,
                ClassificationConfidence.LOW,
                ClassificationSource.UNKNOWN
        );
    }

    private boolean containsNormalized(String text, String searchText) {
        if (text == null || text.isBlank() || searchText == null || searchText.isBlank())
            return false;

        String normalizedText = normalizer.normalize(text);
        String normalizedSearchText = normalizer.normalize(searchText);
        String paddedText = " " + normalizedText + " ";
        String paddedSearchText = " " + normalizedSearchText + " ";
        return paddedText.contains(paddedSearchText);
    }

    private String findMatchingMovie(String text) {
        if (text == null || text.isBlank())
            return null;

        for (String movie : knownMappings.getKnownMovies()) {
            if (containsNormalized(text, movie))
                return movie;
        }
        return null;
    }

    private String findMatchingArtist(String text) {
        if (text == null || text.isBlank())
            return null;

        for (String artist : knownMappings.getKnownArtists()) {
            if (containsNormalized(text, artist))
                return artist;
        }
        return null;
    }

    public boolean looksLikeMovieSoundtrack(String album) {
        if (album == null || album.isBlank())
            return false;

        String normalizedAlbum = album.toLowerCase();

        return normalizedAlbum.contains("original motion picture soundtrack")
                || normalizedAlbum.contains("motion picture soundtrack")
                || normalizedAlbum.contains("original soundtrack")
                || normalizedAlbum.contains("movie soundtrack")
                || normalizedAlbum.contains("film soundtrack")
                || normalizedAlbum.contains("official soundtrack")
                || normalizedAlbum.contains("ost");
    }

    private String extractMovieNameFromAlbum(String album) {
        if (album == null || album.isBlank())
            return null;

        String[] soundtrackMerkers = {
                "(Original Motion Picture Soundtrack)",
                "(Motion Picture Soundtrack)",
                "(Original Soundtrack)",
                "(Movie Soundtrack)",
                "(Film Soundtrack)",
                "(Official Soundtrack)",
                "Original Motion Picture Soundtrack",
                "Motion Picture Soundtrack",
                "Original Soundtrack",
                "Movie Soundtrack",
                "Film Soundtrack",
                "Official Soundtrack"
        };

        for (String marker : soundtrackMerkers) {
            int index = album.toLowerCase().indexOf(marker.toLowerCase());
            if (index >= 0) {
                String movieName = album.substring(0, index).trim();

                if (!movieName.isBlank())
                    return movieName;
            }
        }
        return null;
    }

    private ClassificationResult classifyUsingMusicBrainz(
            Song song,
            MusicBrainzSearchResponse response) {

        //System.out.println();
        //System.out.println("===== MusicBrainz Classification Debug =====");

        if (response == null) {
            //System.out.println("Response is NULL");
            return null;
        }

        if (response.getRecordings() == null) {
            //System.out.println("Recordings list is NULL");
            return null;
        }

        //System.out.println( "Recording count: "+ response.getRecordings().size() );

        if (response.getRecordings().isEmpty()) {
            //System.out.println("No recordings found");
            return null;
        }

        MusicBrainzRecording bestRecording = response.getRecordings().get(0);

        //System.out.println( "Best recording: " + bestRecording.getTitle() );

        //System.out.println("Score: " + bestRecording.getScore());

        if (bestRecording.getScore() < 90) {
            //System.out.println("Score too low");
            return null;
        }

        if (bestRecording.getReleases() == null) {
            //System.out.println("Releases list is NULL");
            return null;
        }

        //System.out.println( "Release count: " + bestRecording.getReleases().size());

        if (bestRecording.getReleases().isEmpty()) {
            //System.out.println("No releases found");
            return null;
        }

        String movieName = null;

        for (MusicBrainzRelease release :
                bestRecording.getReleases()) {

            if (release.getReleaseGroup() == null) {
                //System.out.println("Release has no release group");
                continue;
            }

            MusicBrainzReleaseGroup releaseGroup = release.getReleaseGroup();

            //System.out.println("Release Group: " + releaseGroup.getTitle());

            //System.out.println("Secondary Types: " + releaseGroup.getSecondaryTypes() );

            if (releaseGroup.getSecondaryTypes() == null) {
                continue;
            }

            boolean isSoundTrack = releaseGroup.getSecondaryTypes().stream().anyMatch(type -> "Soundtrack".equalsIgnoreCase(type));

            if (!isSoundTrack) {
                continue;
            }

            String candidate =
                    releaseGroup.getTitle();

            if (candidate == null
                    || candidate.isBlank()) {
                continue;
            }

            if (movieName == null) {

                movieName = candidate;

            } else if (!normalizer.normalize(movieName).equals(normalizer.normalize(candidate))) {

                //System.out.println("Multiple different soundtrack movies found.");

                return null;
            }
        }

        if (movieName == null) {

            //System.out.println("No soundtrack release group found.");

            return null;
        }

        //System.out.println("MusicBrainz classified movie: " + movieName);

        return new ClassificationResult(
                ClassificationCategory.MOVIE,
                movieName,
                ClassificationConfidence.HIGH,
                ClassificationSource.MUSICBRAINZ
        );
    }

}

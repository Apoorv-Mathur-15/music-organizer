package com.apoorv.musicorganizer.discogs;

import com.apoorv.musicorganizer.model.ClassificationCategory;
import com.apoorv.musicorganizer.model.ClassificationConfidence;
import com.apoorv.musicorganizer.model.ClassificationResult;
import com.apoorv.musicorganizer.model.ClassificationSource;
import com.apoorv.musicorganizer.model.Song;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
public class DiscogsClassifier {

    private final DiscogsClient discogsClient;

    public DiscogsClassifier(DiscogsClient discogsClient) {
        this.discogsClient = discogsClient;
    }

    public ClassificationResult classify(Song song) {
        if (song == null || song.getMetadata() == null)
            return null;
        String title = song.getMetadata().title();
        String artist = song.getMetadata().artist();
        if (title == null || title.isBlank())
            return null;

        DiscogsSearchResponse response = discogsClient.search(title, artist);
        if (response == null || response.results() == null || response.results().isEmpty())
            return null;

        return classifyFromResults(response.results(), title);
    }

    private ClassificationResult classifyFromResults(List<DiscogsSearchResult> results, String title) {
        for (DiscogsSearchResult result : results) {
            if (!isRelease(result))
                continue;
            if(!hasSoundtrackEvidence(result))
                continue;

            DiscogsReleaseResponse release = discogsClient.getRelease(result.id());
            if(release == null)
                continue;

            if(!containsTrack(release.tracklist(), title))
                continue;

            String movieName = extractMovieName(result.title());

            if (movieName == null || movieName.isBlank())
                continue;

             return new ClassificationResult(
                        ClassificationCategory.MOVIE,
                        movieName,
                        ClassificationConfidence.MEDIUM,
                        ClassificationSource.DISCOGS
             );
        }
        return null;
    }

    private boolean hasSoundtrackEvidence(DiscogsSearchResult result) {
        String title = result.title();
        if(title == null || title.isBlank())
            return false;
        String normalizedTitle = title.toLowerCase(Locale.ROOT);

        if (normalizedTitle.contains("original motion picture soundtrack"))
            return true;

        if (normalizedTitle.contains("original soundtrack"))
            return true;

        if (normalizedTitle.contains("motion picture soundtrack"))
            return true;

        if(containsIgnoreCase(result.style(), "soundtrack"))
            return looksLikeMovieReleaseTitle(title);

        if(containsIgnoreCase(result.genre(), "stage & screen") && containsIgnoreCase(result.style(), "soundtrack"))
            return looksLikeMovieReleaseTitle(title);
        return false;
    }

    private boolean looksLikeMovieReleaseTitle(String releaseTitle) {
        String normalized = releaseTitle.toLowerCase(Locale.ROOT);
        return normalized.contains("film") || normalized.contains("movie") || normalized.contains("soundtrack") || normalized.contains("motion picture") || normalized.contains("(");
    }

    private String extractMovieName(String releaseTitle) {
        if(releaseTitle == null || releaseTitle.isBlank())
            return null;
        String movieName = releaseTitle.trim();
        movieName = movieName.replaceFirst("(?i)\\s*\\(original motion picture soundtrack\\)\\s*$", "");
        movieName = movieName.replaceFirst("(?i)\\s*\\(original soundtrack\\)\\s*$", "");
        movieName = movieName.replaceFirst("(?i)\\s*-\\s*original motion picture soundtrack\\s*$", "");
        movieName = movieName.replaceFirst("(?i)\\s*-\\s*original soundtrack\\s*$", "");
        movieName = movieName.replaceFirst("\\s*\\([^)]*(?i:film|movie)[^)]*\\)\\s*$", "");
        movieName = movieName.replaceAll("\\s+", " ").trim();

        if (movieName.isBlank() || movieName.contains(" - ") || movieName.length() > 150)
            return null;

        return movieName.trim();
    }

    private boolean containsIgnoreCase(List<String> values, String expected) {
        if(values == null || values.isEmpty())
            return false;
        for (String value : values) {
            if(value != null && value.equalsIgnoreCase(expected))
                return true;
        }
        return false;
    }

    private boolean isRelease(DiscogsSearchResult result) {
        return result != null && "release".equalsIgnoreCase(result.type());
    }

    private boolean containsTrack(List<DiscogsTrack> tracklist, String songTitle) {
        if(tracklist == null || tracklist.isEmpty() || songTitle == null || songTitle.isBlank())
            return false;

        String normalizedSongTitle = normalizeTrackTitle(songTitle);

        for(DiscogsTrack track : tracklist) {
            if(track == null || track.title() == null || track.title().isBlank())
                continue;

            String normalizedTrackTitle = normalizeTrackTitle(track.title());

            if(normalizedTrackTitle.equalsIgnoreCase(normalizedSongTitle))
                return true;

            if(normalizedTrackTitle.startsWith(normalizedSongTitle + " "))
                return true;

            if(normalizedSongTitle.startsWith(normalizedTrackTitle + " "))
                return true;
        }

        return false;
    }

    private String normalizeTrackTitle(String value) {
        if(value == null || value.isBlank())
            return "";

        return value.toLowerCase(Locale.ROOT)
                .replaceAll("\\([^)]*\\)", " ")
                .replaceAll("\\[[^]]*\\]", " ")
                .replaceAll("[^a-z0-9]+", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

}

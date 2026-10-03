package com.apoorv.musicorganizer.musicbrainz;

import com.apoorv.musicorganizer.config.MusicOrganizerProperties;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class MusicBrainzClient {

    private static final String BASE_URL = "https://musicbrainz.org/ws/2";
    private static final String USER_AGENT = "MusicOrganizer/1.0 (music-organizer-local)";
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final MusicOrganizerProperties properties;
    private final MusicBrainzTitleCleaner musicBrainzTitleCleaner;
    private final ConcurrentHashMap<String, Optional<MusicBrainzSearchResponse>> cache = new ConcurrentHashMap<>();
    private long lastRequestTime = 0;

    public MusicBrainzClient(ObjectMapper objectMapper, MusicOrganizerProperties properties, MusicBrainzTitleCleaner musicBrainzTitleCleaner) {
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.musicBrainzTitleCleaner = musicBrainzTitleCleaner;
        this.httpClient = HttpClient.newHttpClient();
    }

    public MusicBrainzSearchResponse searchRecording(String title, String artist) {

        String cacheKey = createCacheKey(title, artist);
        Optional<MusicBrainzSearchResponse> cacheResponse = cache.get(cacheKey);

        if (cacheResponse != null) {
            System.out.println("MusicBrainz hit cache: " + title + " | " + artist);
            return cacheResponse.orElse(null);
        }

        StringBuilder query = new StringBuilder();

        if (title != null && !title.isBlank()) {
            query.append("recording:\"").append(title).append("\"");
        }

        if (artist != null && !artist.isBlank()) {

            if (!query.isEmpty()) {
                query.append(" AND ");
            }

            query.append("artist:\"").append(artist).append("\"");
        }

        if (query.isEmpty()) {
            return null;
        }

        String encodedQuery = URLEncoder.encode(query.toString(), StandardCharsets.UTF_8);

        String url = BASE_URL + "/recording?query=" + encodedQuery + "&fmt=json" + "&limit=5";

        HttpRequest request =
                HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("User-Agent", USER_AGENT)
                        .header("Accept", "application/json")
                        .GET()
                        .build();

        int maxRetries = properties.getMusicbrainzMaxRetries();

        long retryDelay = properties.getMusicbrainzRetryDelayMs();

        for (int attempt = 0; attempt <= maxRetries; attempt++) {

            try {

                waitForRateLimit();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                int statusCode = response.statusCode();

                if (statusCode == 200) {
                    MusicBrainzSearchResponse musicBrainzResponse = objectMapper.readValue(response.body(), MusicBrainzSearchResponse.class);
                    cache.put(cacheKey, Optional.ofNullable(musicBrainzResponse));
                    return musicBrainzResponse;
                }

                boolean retryable = statusCode == 429 || statusCode >= 500;

                if (!retryable) {
                    throw new RuntimeException("MusicBrainz returned HTTP status " + statusCode);
                }

                if (attempt == maxRetries) {

                    throw new RuntimeException("MusicBrainz request failed after " + (maxRetries + 1) + " attempts. HTTP status: " + statusCode);
                }

                long currentDelay = retryDelay * (1L << attempt);

                System.out.println("MusicBrainz returned HTTP " + statusCode + ". Retrying in " + currentDelay + " ms...");

                Thread.sleep(currentDelay);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("MusicBrainz retry interrupted", e);

            } catch (java.io.IOException e) {

                if (attempt == maxRetries)
                    throw new RuntimeException("MusicBrainz request failed after retries", e);

                long currentDelay =
                        retryDelay * (1L << attempt);

                System.out.println("MusicBrainz connection failed. " + "Retrying in " + currentDelay + " ms...");

                try {
                    Thread.sleep(currentDelay);

                } catch (InterruptedException interruptedException) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("MusicBrainz retry interrupted", interruptedException);
                }
            }
        }
        return null;
    }

    private String cleanTitle(String title) {
        if (title == null || title.isBlank())
            return title;
        String cleaned = title.trim();
        int separatorIndex = title.indexOf(" - ");
        if (separatorIndex > 0)
            cleaned = cleaned.substring(0, separatorIndex);
        return cleaned;
    }

    private synchronized void waitForRateLimit() {
        long currentTime = System.currentTimeMillis();
        long elapsedTime = currentTime - lastRequestTime;

        long minimumInterval = 1000;
        if (elapsedTime < minimumInterval) {
            long waitTime = minimumInterval - elapsedTime;

            try {
                Thread.sleep(waitTime);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("MusicBrainz rate-limit wait interrupted", e);
            }
        }
        lastRequestTime = System.currentTimeMillis();
    }

    private String createCacheKey(String title, String artist) {
        String normalizedTitle = title == null ? "" : title.trim().toLowerCase();
        String normalizedArtist = artist == null ? "" : artist.trim().toLowerCase();
        return normalizedTitle + "|" + normalizedArtist;
    }

}

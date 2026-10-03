package com.apoorv.musicorganizer.discogs;

import com.apoorv.musicorganizer.config.MusicOrganizerProperties;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
public class DiscogsClient {

    private static final String BASE_URL = "https://api.discogs.com/database/search";
    private static final String USER_AGENT = "MusicOrganizer/1.0 (music-organizer-local)";
    private static final String RELEASE_URL = "https://api.discogs.com/release";

    private static final long MIN_REQUEST_INTERVAL_MS = 1000;

    private final DiscogsHttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final MusicOrganizerProperties properties;
    private final DiscogsQueryNormalizer queryNormalizer;

    private final ConcurrentHashMap<String, DiscogsSearchResponse> searchCache = new ConcurrentHashMap<>();

    private final ConcurrentHashMap<Long, DiscogsReleaseResponse> releaseCache = new ConcurrentHashMap<>();

    private long lastRequestTime = 0;


    public DiscogsClient(DiscogsHttpClient httpClient, ObjectMapper objectMapper, MusicOrganizerProperties properties, DiscogsQueryNormalizer queryNormalizer) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.queryNormalizer = queryNormalizer;
    }

    public DiscogsSearchResponse search(String title, String artist) {
        if (!properties.isDiscogsEnabled())
            return null;

        String cleanedTitle = queryNormalizer.cleanTitle(title);
        String cleanedArtist = queryNormalizer.cleanTitle(artist);

        if (cleanedTitle.isBlank())
            return null;

        String cacheKey = queryNormalizer.buildCacheKey(cleanedTitle, cleanedArtist);

        DiscogsSearchResponse cacheResponse = searchCache.get(cacheKey);

        if(cacheResponse != null){
            System.out.println("Discorgs cache hit: "+ cleanedArtist + " | " + cleanedTitle);
            return cacheResponse;
        }

        String query = buildQuery(cleanedTitle, cleanedArtist);

        System.out.println("Discogs query: " + query);

        DiscogsSearchResponse response = executeSearch(query);

        if(response != null)
            searchCache.put(cacheKey, response);
        return response;
    }

    private String buildQuery(String title, String artist) {
        if (artist == null || artist.isBlank())
            return title;

        return title + " " + artist;
    }

    private DiscogsSearchResponse executeSearch(String query) {
        int maxRetries = Math.max(1, properties.getDiscogsMaxRetries());

        String encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8);

        String url = BASE_URL + "?q=" + encodedQuery+ "&type=release" + "&per_page=5";

        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                waitForRateLimit();

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("User-Agent", USER_AGENT)
                        .header("Authorization", "Discogs token=" + properties.getDiscogsApiToken())
                        .GET().build();

                HttpResponse<String> response = httpClient.send(request);
                int statusCode = response.statusCode();
                if (statusCode == 200) {
                    try {
                        return objectMapper.readValue(response.body(), DiscogsSearchResponse.class);
                    }
                    catch (Exception e) {
                        System.out.println("Discogs query parsing failed: " + e.getMessage());
                        return null;
                    }
                }

                if (statusCode == 429 || statusCode >= 500) {
                    System.out.println("Discogs returned HTTP " + statusCode + ". Attempt " + attempt + "/" + maxRetries);

                    sleepBeforeRetry(attempt);
                    continue;
                }
                System.out.println("Discogs request failed with HTTP " + statusCode);

                return null;
            } catch (Exception e) {
                System.out.println("Discogs request failed: " + e.getMessage());

                sleepBeforeRetry(attempt);
            }
        }
        return null;
    }

    private synchronized void waitForRateLimit() {
        long currentTime = System.currentTimeMillis();
        long elapsed = currentTime - lastRequestTime;
        if (lastRequestTime > 0 && elapsed < MIN_REQUEST_INTERVAL_MS) {
            long waitTime = MIN_REQUEST_INTERVAL_MS - elapsed;
            try {
                Thread.sleep(waitTime);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Discogs rate-limit wait interrupted", e);
            }
        }
        lastRequestTime = System.currentTimeMillis();
    }

    private void sleepBeforeRetry(int attempt) {
        if (attempt >= properties.getDiscogsMaxRetries())
            return;

        long delay = properties.getDiscogsRetryDelayMs() * attempt;
        try {
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Discogs retry interrupted", e);
        }
    }

    public DiscogsReleaseResponse getRelease(Long releaseId) {
        if (!properties.isDiscogsEnabled())
            return null;
        if(releaseId == null)
            return null;

        DiscogsReleaseResponse cachedResponse = releaseCache.get(releaseId);
        if(cachedResponse != null){
            System.out.println("Discogs release cache hit: " + releaseId);
            return cachedResponse;
        }

        String url = RELEASE_URL + releaseId;

        DiscogsReleaseResponse response = executeReleaseRequest(url);

        if(response != null){
            releaseCache.put(releaseId, response);
        }
        return response;
    }

    private DiscogsReleaseResponse executeReleaseRequest(String url) {
        int maxRetries = Math.max(1, properties.getDiscogsMaxRetries());

        for(int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                waitForRateLimit();

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("User-Agent", USER_AGENT)
                        .header("Authorization", "Discogs token=" + properties.getDiscogsApiToken())
                        .GET().build();

                HttpResponse<String> response = httpClient.send(request);
                int statusCode = response.statusCode();
                if (statusCode == 200) {
                    try {
                        return objectMapper.readValue(response.body(), DiscogsReleaseResponse.class);
                    } catch (Exception e) {
                        System.out.println("Discogs release parsing failed: " + e.getMessage());
                        return null;
                    }
                }
                if(statusCode == 429 || statusCode >= 500) {
                    System.out.println("Discogs release returned HTTP " + statusCode + ". Attempt " + attempt + "/" + maxRetries);
                    sleepBeforeRetry(attempt);
                    continue;
                }

                System.out.println("Discogs release lookup failed with HTTP " + statusCode);
                return null;
            }
            catch (Exception e) {
                System.out.println("Discogs release request failed: " + e.getMessage());
                sleepBeforeRetry(attempt);
            }
        }

        return null;
    }
}

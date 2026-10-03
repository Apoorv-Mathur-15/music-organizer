package com.apoorv.musicorganizer.discogs;

import com.apoorv.musicorganizer.config.MusicOrganizerProperties;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.net.http.HttpResponse;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;


public class DiscogsClientTest {

    @Test
    void shouldParseSuccessfulDiscorgsResponse() throws Exception {
        DiscogsHttpClient httpClient = mock(DiscogsHttpClient.class);
        MusicOrganizerProperties properties = new MusicOrganizerProperties();

        properties.setDiscogsEnabled(true);
        properties.setDiscogsApiToken("test-token");
        properties.setDiscogsMaxRetries(3);
        properties.setDiscogsRetryDelayMs(1);

        ObjectMapper objectMapper = new ObjectMapper();
        HttpResponse<String> response = mock(HttpResponse.class);

        when(response.statusCode()).thenReturn(200);

        when(response.body()).thenReturn("""
                    {
                      "results": [
                        {
                          "id": 12345,
                          "type": "release",
                          "title": "Aashiqui",
                          "country": "India",
                          "year": 1990,
                          "format": ["Album"],
                          "label": ["T-Series"],
                          "genre": ["Pop"],
                          "style": ["Bollywood"],
                          "resource_url": "https://api.discogs.com/releases/12345"
                        }
                      ]
                    }
                   """);
        when(httpClient.send(any())).thenReturn(response);
        DiscogsClient client = createClient(httpClient, objectMapper, properties);
        DiscogsSearchResponse result = client.search( "Nazar Ke Samne", "Kumar Sanu");

        assertNotNull(result);
        assertNotNull(result.results());

        assertEquals(1, result.results().size());

        var release = result.results().get(0);

        assertEquals(12345L, release.id());
        assertEquals("release", release.type());
        assertEquals("Aashiqui", release.title());
        assertEquals(1990, release.year());
        assertEquals("India", release.country());

        verify(httpClient, times(1)).send(any());
    }
    @Test
    void shouldNotCallDiscogsWhenDisabled() throws Exception {
        DiscogsHttpClient httpClient = mock(DiscogsHttpClient.class);
        MusicOrganizerProperties properties = new MusicOrganizerProperties();
        properties.setDiscogsEnabled(false);
        DiscogsClient client = createClient(httpClient, new ObjectMapper(), properties);
        DiscogsSearchResponse result = client.search( "Nazar Ke Samne", "Kumar Sanu");
        assertNull(result);
        verify(httpClient, never()).send(any());
    }

    @Test
    void shouldNotCallDiscogsWhenTitleIsMissing() throws Exception {
        DiscogsHttpClient httpClient = mock(DiscogsHttpClient.class);
        MusicOrganizerProperties properties = new MusicOrganizerProperties();
        properties.setDiscogsEnabled(true);
        DiscogsClient client = createClient(httpClient, new ObjectMapper(), properties);
        DiscogsSearchResponse result = client.search( null, "Kumar Sanu");
        assertNull(result);
        verify(httpClient, never()).send(any());
    }

    @Test
    void shouldRetryWhenDiscogsReturns429() throws Exception {
        DiscogsHttpClient httpClient = mock(DiscogsHttpClient.class);
        MusicOrganizerProperties properties = new MusicOrganizerProperties();
        properties.setDiscogsEnabled(true);
        properties.setDiscogsApiToken("test-token");
        properties.setDiscogsMaxRetries(3);
        properties.setDiscogsRetryDelayMs(1);
        ObjectMapper objectMapper = new ObjectMapper();
        HttpResponse<String> rateLimitResponse = mock(HttpResponse.class);
        when(rateLimitResponse.statusCode()).thenReturn(429);
        HttpResponse<String> successResponse = mock(HttpResponse.class);
        when(successResponse.statusCode()).thenReturn(200);
        when(successResponse.body())
                .thenReturn("""
                {
                  "results": [
                    {
                      "id": 12345,
                      "type": "release",
                      "title": "Aashiqui",
                      "country": "India",
                      "year": 1990
                    }
                  ]
                }
                """);
        when(httpClient.send(any())).thenReturn(rateLimitResponse).thenReturn(successResponse);
        DiscogsClient client = createClient(httpClient, objectMapper, properties);
        DiscogsSearchResponse result = client.search("Nazar Ke Samne", "Kumar Sanu");
        assertNotNull(result);
        assertNotNull(result.results());
        assertEquals(1, result.results().size());
        assertEquals(12345L, result.results().get(0).id());
        verify(httpClient, times(2)).send(any());
    }

    @Test
    void shouldRetryWhenDiscogsReturns503() throws Exception {
        DiscogsHttpClient httpClient = mock(DiscogsHttpClient.class);
        MusicOrganizerProperties properties = new MusicOrganizerProperties();
        properties.setDiscogsEnabled(true);
        properties.setDiscogsApiToken("test-token");
        properties.setDiscogsMaxRetries(3);
        properties.setDiscogsRetryDelayMs(1);
        ObjectMapper objectMapper = new ObjectMapper();
        HttpResponse<String> failureResponse  = mock(HttpResponse.class);
        when(failureResponse.statusCode()).thenReturn(503);
        HttpResponse<String> successResponse = mock(HttpResponse.class);
        when(successResponse.statusCode()).thenReturn(200);
        when(successResponse.body()).thenReturn("""
                {
                  "results": []
                }
               """);
        when(httpClient.send(any())).thenReturn(failureResponse).thenReturn(successResponse);
        DiscogsClient client = createClient(httpClient, objectMapper, properties);
        DiscogsSearchResponse result = client.search("Aahatein", "Agnee");
        assertNotNull(result);
        assertNotNull(result.results());
        assertTrue(result.results().isEmpty());
        verify(httpClient, times(2)).send(any());
    }

    @Test
    void shouldReturnNullAfterMaxRetries() throws Exception {

        DiscogsHttpClient httpClient = mock(DiscogsHttpClient.class);
        MusicOrganizerProperties properties = new MusicOrganizerProperties();
        properties.setDiscogsEnabled(true);
        properties.setDiscogsApiToken("test-token");
        properties.setDiscogsMaxRetries(3);
        properties.setDiscogsRetryDelayMs(1);
        ObjectMapper objectMapper = new ObjectMapper();
        HttpResponse<String> failureResponse = mock(HttpResponse.class);
        when(failureResponse.statusCode()).thenReturn(503);
        when(httpClient.send(any())).thenReturn(failureResponse).thenReturn(failureResponse).thenReturn(failureResponse);
        DiscogsClient client = createClient(httpClient, objectMapper, properties);
        DiscogsSearchResponse result = client.search("Aahatein", "Agnee");
        assertNull(result);
        verify(httpClient, times(3)).send(any());
    }

    @Test
    void shouldGetReleaseDetails() throws Exception {
        DiscogsHttpClient httpClient = mock(DiscogsHttpClient.class);
        MusicOrganizerProperties properties = new MusicOrganizerProperties();

        properties.setDiscogsEnabled(true);
        properties.setDiscogsApiToken("test-token");
        properties.setDiscogsMaxRetries(3);
        properties.setDiscogsRetryDelayMs(1);

        ObjectMapper objectMapper = new ObjectMapper();
        HttpResponse<String> response = mock(HttpResponse.class);

        when(response.statusCode()).thenReturn(200);

        when(response.body())
                .thenReturn("""
                {
                  "id": 12345,
                  "title": "Aashiqui",
                  "genres": ["Pop"],
                  "styles": ["Soundtrack", "Bollywood"],
                  "artists": [
                    {
                      "name": "Various"
                    }
                  ],
                  "tracklist": [
                    {
                      "position": "A1",
                      "title": "Nazar Ke Samne",
                      "duration": "05:40"
                    }
                  ]
                }
                """);
        when(httpClient.send(any())).thenReturn(response);
        DiscogsClient client = createClient(httpClient, objectMapper, properties);
        DiscogsReleaseResponse result = client.getRelease(12345L);

        assertNotNull(result);
        assertEquals(12345L, result.id());
        assertEquals("Aashiqui", result.title());
        assertNotNull(result.tracklist());
        assertEquals(1, result.tracklist().size());

        DiscogsTrack track = result.tracklist().get(0);

        assertEquals("A1", track.position());
        assertEquals("Nazar Ke Samne", track.title());
        assertEquals("05:40", track.duration());
        assertEquals(List.of("Pop"), result.genres());
        assertEquals(List.of("Soundtrack", "Bollywood"), result.styles());
        assertNotNull(result.artists());
        assertEquals("Various", result.artists().get(0).name());

        verify(httpClient, times(1)).send(any());
    }

    @Test
    void shouldCacheReleaseDetails() throws Exception {

        DiscogsHttpClient httpClient = mock(DiscogsHttpClient.class);
        MusicOrganizerProperties properties = new MusicOrganizerProperties();

        properties.setDiscogsEnabled(true);
        properties.setDiscogsApiToken("test-token");
        properties.setDiscogsMaxRetries(3);
        properties.setDiscogsRetryDelayMs(1);

        ObjectMapper objectMapper = new ObjectMapper();
        HttpResponse<String> response = mock(HttpResponse.class);

        when(response.statusCode()).thenReturn(200);

        when(response.body())
                .thenReturn("""
                    {
                      "id": 12345,
                      "title": "Aashiqui",
                      "genres": ["Pop"],
                      "styles": ["Soundtrack"],
                      "tracklist": [
                        {
                          "position": "A1",
                          "title": "Nazar Ke Samne",
                          "duration": "05:40"
                        }
                      ]
                    }
                    """);
        when(httpClient.send(any())).thenReturn(response);

        DiscogsClient client = createClient(httpClient, objectMapper, properties);
        DiscogsReleaseResponse first = client.getRelease(12345L);
        DiscogsReleaseResponse second = client.getRelease(12345L);

        assertNotNull(first);
        assertNotNull(second);
        assertEquals(first.title(), second.title());

        verify(httpClient, times(1)).send(any());
    }


    private DiscogsClient createClient(DiscogsHttpClient httpClient, ObjectMapper objectMapper, MusicOrganizerProperties properties) {
        return new DiscogsClient(httpClient, objectMapper, properties, new DiscogsQueryNormalizer());
    }
}

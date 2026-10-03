package com.apoorv.musicorganizer.discogs;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

@Component
public class DiscogsHttpClient {

    private final HttpClient httpClient;

    public DiscogsHttpClient() {
        this.httpClient = HttpClient.newHttpClient();
    }

    public HttpResponse<String> send(HttpRequest request) throws IOException, InterruptedException {
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }
}

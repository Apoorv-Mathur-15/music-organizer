package com.apoorv.musicorganizer.classification;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
public class KnownMappings {


    private final List<String> knownMovies;
    private final List<String> knownArtists;

    public KnownMappings() {
        knownArtists = load("known-artists.txt");
        knownMovies = load("known-movies.txt");
    }

    private List<String> load(String fileName) {

        try {
            ClassPathResource resource = new ClassPathResource(fileName);
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
                return reader.lines()
                        .map(String::trim)
                        .filter(line -> !line.isBlank())
                        .toList();
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load mapping file: " + fileName, e);
        }
    }

    public List<String> getKnownMovies() {
        return knownMovies;
    }

    public List<String> getKnownArtists() {
        return knownArtists;
    }
}

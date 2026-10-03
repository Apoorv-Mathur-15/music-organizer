package com.apoorv.musicorganizer.discogs;

import org.springframework.stereotype.Component;

@Component
public class DiscogsQueryNormalizer {

    public String cleanTitle(String title) {
        if(title == null || title.isEmpty())
            return "";

        String cleaned = title.trim();
        String[] suffixes = {" - www.Songs.PK", " - www.SongsPk.info", " - www.SongsMp3.Net", " - YouTube", " (YouTube)", " - online-audio-converter.com"};

        for(String suffix : suffixes) {
            if(cleaned.toLowerCase().endsWith(suffix.toLowerCase()))
                cleaned = cleaned.substring(0, cleaned.length() - suffix.length()).trim();
        }
        cleaned = cleaned.replaceAll("(?i)\\s*\\(MP3[_ ]?\\d+K\\)\\s*$", "");
        cleaned = cleaned.replaceAll("(?i)\\s*\\[MP3[_ ]?\\d+K\\]\\s*$", "");
        cleaned = cleaned.replaceAll("(?i)\\s*[-|_]\\s*(official music video|official video|lyrics?|lyric video)\\s*$", "");
        cleaned = cleaned.replaceAll("\\s+", " ").trim();
        return cleaned;
    }

    public String cleanArtist(String artist) {
        if(artist == null || artist.isBlank())
            return "";
        return artist.replaceAll("\\s+", " ").trim();
    }

    public String buildCacheKey(String title, String artist) {
        String normalizedTitle = normalizeForKey(cleanTitle(title));
        String normalizedArtist = normalizeForKey(cleanArtist(artist));

        return normalizedTitle + "|" + normalizedArtist;
    }

    private String normalizeForKey(String value) {
        if(value == null || value.isBlank())
            return "";

        return value.toLowerCase().replaceAll("[^a-z0-9]+", " ").replaceAll("\\s+", " ").trim();
    }
}

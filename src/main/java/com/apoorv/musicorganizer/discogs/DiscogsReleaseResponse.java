package com.apoorv.musicorganizer.discogs;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record DiscogsReleaseResponse(

        @JsonProperty("id")
        Long id,

        @JsonProperty("title")
        String title,

        @JsonProperty("artists")
        List<DiscogsReleaseArtist> artists,

        @JsonProperty("genres")
        List<String> genres,

        @JsonProperty("styles")
        List<String> styles,

        @JsonProperty("tracklist")
        List<DiscogsTrack> tracklist

) {
}

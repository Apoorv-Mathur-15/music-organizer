package com.apoorv.musicorganizer.discogs;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record DiscogsSearchResult(
        @JsonProperty("id")
        Long id,

        @JsonProperty("type")
        String type,

        @JsonProperty("title")
        String title,

        @JsonProperty("country")
        String country,

        @JsonProperty("year")
        Integer year,

        @JsonProperty("format")
        List<String> format,

        @JsonProperty("label")
        List<String> label,

        @JsonProperty("genre")
        List<String> genre,

        @JsonProperty("style")
        List<String> style,

        @JsonProperty("resource_url")
        String resourceUrl
) {


}

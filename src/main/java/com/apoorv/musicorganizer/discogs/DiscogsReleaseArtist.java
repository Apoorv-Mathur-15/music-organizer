package com.apoorv.musicorganizer.discogs;

import com.fasterxml.jackson.annotation.JsonProperty;

public record DiscogsReleaseArtist(

        @JsonProperty("name")
        String name

) {
}

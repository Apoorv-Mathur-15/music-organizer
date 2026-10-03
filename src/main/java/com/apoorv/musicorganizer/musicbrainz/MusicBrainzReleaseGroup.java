package com.apoorv.musicorganizer.musicbrainz;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public class MusicBrainzReleaseGroup {

    private String title;
    @JsonProperty("secondary-types")
    private List<String> secondaryTypes;

    public String getTitle() {
        return title;
    }

    public List<String> getSecondaryTypes() {
        return secondaryTypes;
    }
}

package com.apoorv.musicorganizer.musicbrainz;

import com.fasterxml.jackson.annotation.JsonProperty;

public class MusicBrainzRelease {

    private String title;
    @JsonProperty("release-group")
    private MusicBrainzReleaseGroup releaseGroup;

    public String getTitle() {
        return title;
    }

    public MusicBrainzReleaseGroup getReleaseGroup() {
        return releaseGroup;
    }

    @Override
    public String toString() {
        if (releaseGroup == null)
            return title;

        return title + " | ReleaseGroup: " + releaseGroup.getTitle() + " | Types: " + releaseGroup.getSecondaryTypes();
    }
}

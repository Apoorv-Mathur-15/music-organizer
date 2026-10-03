package com.apoorv.musicorganizer.musicbrainz;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public class MusicBrainzRecording {

    private String id;
    private String title;
    private int score;
    private Integer length;

    @JsonProperty("artist-credit")
    private List<MusicBrainzArtistCredit> artistCredit;

    private List<MusicBrainzRelease> releases;

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public int getScore() {
        return score;
    }

    public Integer getLength() {
        return length;
    }

    public List<MusicBrainzArtistCredit> getArtistCredit() {
        return artistCredit;
    }

    public List<MusicBrainzRelease> getReleases() {
        return releases;
    }
}

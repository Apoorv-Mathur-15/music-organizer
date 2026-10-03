package com.apoorv.musicorganizer.musicbrainz;

import java.util.List;

public class MusicBrainzSearchResponse {

    private int count;
    private int offset;
    private List<MusicBrainzRecording> recordings;

    public int getCount() {
        return count;
    }

    public int getOffset() {
        return offset;
    }

    public List<MusicBrainzRecording> getRecordings() {
        return recordings;
    }
}

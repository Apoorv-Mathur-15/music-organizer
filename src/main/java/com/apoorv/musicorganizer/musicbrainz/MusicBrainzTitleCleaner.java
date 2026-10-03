package com.apoorv.musicorganizer.musicbrainz;

import org.springframework.stereotype.Component;

@Component
public class MusicBrainzTitleCleaner {

    public String clean(String title) {
        if (title == null || title.isBlank())
            return title;
        String cleaned = title.trim();
        String[] unwantedSuffixes = {" - www.Songs.PK", " - www.SongsPk.info", " - www.SongsMp3.Net", " - YouTube", " (YouTube)", " - online-audio-converter.com", "(MP3_320K)", "(Official Music Video)", "(Official Video)", "(Official Audio)", "(Lyric Video)"};
        for (String suffix : unwantedSuffixes) {
            if (cleaned.toLowerCase().endsWith(suffix.toLowerCase())) {
                cleaned = cleaned.substring(0, cleaned.length() - suffix.length()).trim();
                break;
            }
        }
        return cleaned;
    }
}

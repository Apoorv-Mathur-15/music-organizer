package com.apoorv.musicorganizer.duplicate;

import com.apoorv.musicorganizer.model.Song;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class DuplicateDetector {
    private final DuplicateKeyBuilder keyBuilder;
    private final Map<String, Path> seenSongs = new HashMap<>();

    public DuplicateDetector(DuplicateKeyBuilder keyBuilder) {
        this.keyBuilder = keyBuilder;
    }

    public DuplicateResult check(Song song) {
        List<String> keys = keyBuilder.buildKeys(song);
        if (keys.isEmpty())
            return DuplicateResult.original(null);

        for (String key : keys) {
            Path existingPath = seenSongs.get(key);
            if (existingPath != null)
                return DuplicateResult.duplicate(existingPath, key);
        }

        for (String key : keys) {
            seenSongs.put(key, song.getFilePath());
        }
        return DuplicateResult.original(keys.get(0));
    }

    public void clear() {
        seenSongs.clear();
    }

    public int getTrackedSongCount() {
        return seenSongs.size();
    }
}

package com.apoorv.musicorganizer.duplicate;

import java.nio.file.Path;

public record DuplicateResult(boolean duplicate, Path originalFile, String key) {

    public static DuplicateResult original(String key) {
        return new DuplicateResult(false, null, key);
    }

    public static DuplicateResult duplicate(Path originalFile, String key) {
        return new DuplicateResult(true, originalFile, key);
    }
}

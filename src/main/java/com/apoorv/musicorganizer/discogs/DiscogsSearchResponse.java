package com.apoorv.musicorganizer.discogs;

import java.util.List;

public record DiscogsSearchResponse(List<DiscogsSearchResult> results) {
}

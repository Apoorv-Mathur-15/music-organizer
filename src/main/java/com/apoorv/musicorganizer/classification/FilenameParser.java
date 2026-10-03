package com.apoorv.musicorganizer.classification;

import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class FilenameParser {

    private static final Pattern MOVIE_PATTERN = Pattern.compile("\\{\\s*film\\s*[_:\\-]\\s*([^}]+)\\}", Pattern.CASE_INSENSITIVE);

    private static final Pattern TITLE_ARTIST_PATTERN = Pattern.compile("^\\s*(.+?)\\s+-\\s+(.+?)\\s+-\\s+(.+?)\\s*$");

    public String extractMovieName(String filename) {
        if (filename == null || filename.isBlank())
            return null;

        Matcher matcher = MOVIE_PATTERN.matcher(filename);
        if (!matcher.find())
            return null;
        String movieName = matcher.group(1)
                .replace('_', ' ')
                .replaceAll("\\s+", " ")
                .trim();

        if (movieName.isBlank())
            return null;
        return toTitleCase(movieName);
    }

    public FilenameInfo extractTitleArtist(String filename) {
        if (filename == null || filename.isBlank())
            return null;

        String nameWithoutExtension = removeExtension(filename);
        Matcher matcher = TITLE_ARTIST_PATTERN.matcher(nameWithoutExtension);
        if (!matcher.matches())
            return null;

        String prefix = cleanPart(matcher.group(1));
        String title = cleanPart(matcher.group(2));
        String artist = cleanPart(matcher.group(3));

        if (prefix == null || title == null || artist == null)
            return null;

        return new FilenameInfo(prefix, title, artist);
    }

    private String removeExtension(String filename) {
        int lastDot = filename.lastIndexOf('.');
        if (lastDot < 0)
            return filename;

        return filename.substring(0, lastDot);
    }

    private String cleanPart(String value) {
        if (value == null || value.isBlank())
            return null;

        return value
                .replace('_', ' ')
                .replaceAll("\\s+", " ")
                .trim();
    }

    private String toTitleCase(String text) {
        String[] words = text.toLowerCase().split(" ");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (word.isBlank())
                continue;
            if (!word.isEmpty())
                result.append(" ");
            result.append(Character.toUpperCase(word.charAt(0)));
            if (word.length() > 1)
                result.append(word.substring(1));
        }
        return result.toString();
    }

    public record FilenameInfo(String prefix, String title, String artist) {
    }
}

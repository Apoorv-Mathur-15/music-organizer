package com.apoorv.musicorganizer.classification;

import org.springframework.stereotype.Component;

@Component
public class TextNormalizer {
    public String normalize(String text) {

        if (text == null || text.isBlank())
            return "";

        return text.toLowerCase()
                .replace('_', ' ')
                .replace('-', ' ')
                .replaceAll("\\s+", " ")
                .trim();
    }
}

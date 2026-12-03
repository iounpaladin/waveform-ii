package com.steinbergfour.max.model;

import com.steinbergfour.max.production.ValidationException;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record Hotkey(String key, boolean shift, boolean control, boolean alt) {
    @Override
    public String toString() {
        String mods =
                Stream.of(shift ? "SHIFT" : "", control ? "CONTROL" : "", alt ? "ALT" : "")
                        .filter(s -> !s.isEmpty())
                        .collect(Collectors.joining("+"));

        return mods + (mods.isEmpty() ? "" : "+") + key;
    }

    public static Hotkey of(String hotkey) { // this is basically just to canonicalise a hotkey
        boolean shift = false;
        boolean control = false;
        boolean alt = false;
        String part = "";

        for (var i : hotkey.split("\\+")) {
            var j = i.toLowerCase(Locale.ROOT);
            if (j.equals("ctrl") || j.equals("control")) {
                control = true;
            } else if (j.equals("alt")) {
                alt = true;
            } else if (j.equals("shift")) {
                shift = true;
            } else {
                if (!part.isEmpty()) {
                    throw new RuntimeException(String.format("Unknown hotkey. Seen part %s and %s and both were treated as non-modifiers.", part, j));
                }

                if (j.length() == 1 && j.charAt(0) >= '0' && j.charAt(0) <= '9') {
                    part = String.format("DIGIT%d", j.charAt(0) - '0');
                } else {
                    part = j.toUpperCase(Locale.ROOT); // canonicalise
                }
            }
        }

        return new Hotkey(part, shift, control, alt);
    }
}

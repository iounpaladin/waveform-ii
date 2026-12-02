package com.steinbergfour.max.production;

import com.steinbergfour.max.model.Show;

public final class ShowValidator {
    public static void validate(Show show) throws ValidationException {
        // things to validate:
        // - audioRoot exists
        // - all referenced audio files exist
        // - all filters have the right keys
        // - all referenced filters exist
        // - hotkeys are unique
        // - all referenced cues exist

        // todo: implement
        return;
    }
}

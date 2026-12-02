package com.steinbergfour.max.production;

import com.steinbergfour.max.model.Show;
import tools.jackson.core.json.JsonReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;

public final class ShowLoader {
    private static final JsonMapper MAPPER = JsonMapper.builder()
            .enable(JsonReadFeature.ALLOW_JAVA_COMMENTS)               // // comments in show files
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES) // catch typos
            .build();

    public static Show load(Path file) {
        return MAPPER.readValue(file.toFile(), Show.class);
    }
}

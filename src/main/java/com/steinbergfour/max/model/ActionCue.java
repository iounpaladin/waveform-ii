package com.steinbergfour.max.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record ActionCue(
        String id,
        String number,
        String name,
        String group,
        String hotkey,
        Note note,
        Action action,
        List<String> targets,
        ActionParams params) implements Cue {

    public ActionCue {
        targets = targets == null ? List.of() : List.copyOf(targets);
    }

    public enum Action {
        @JsonProperty("pause")  PAUSE,
        @JsonProperty("resume") RESUME,
        @JsonProperty("stop")   STOP,
        @JsonProperty("fade")   FADE,
        @JsonProperty("skip")   SKIP,
        @JsonProperty("break")  BREAK
    }
}

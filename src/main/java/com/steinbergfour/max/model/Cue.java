package com.steinbergfour.max.model;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "kind")
@JsonSubTypes({
        @JsonSubTypes.Type(value = AudioCue.class,  name = "audio"),
        @JsonSubTypes.Type(value = ActionCue.class, name = "action")
})
public sealed interface Cue permits AudioCue, ActionCue {
    String id();
    String number();
    String group();
    String name();
    String hotkey();   // nullable
    Note note();       // nullable
}

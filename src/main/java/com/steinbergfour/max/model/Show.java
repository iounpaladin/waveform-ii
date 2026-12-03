package com.steinbergfour.max.model;

import java.util.List;
import java.util.Map;

public record Show(
        int version,
        Production production,
        Map<String, GroupSpec> groups,
        List<OutputSpec> outputs,
        Map<String, List<FilterSpec>> filterPresets,
        List<Cue> cues) {

    public Show {
        outputs = outputs == null ? List.of() : List.copyOf(outputs);
        groups = groups == null ? Map.of() : Map.copyOf(groups);
        filterPresets = filterPresets == null ? Map.of() : Map.copyOf(filterPresets);
        cues = cues == null ? List.of() : List.copyOf(cues);
    }
}

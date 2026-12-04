package com.steinbergfour.max.audio.engine;

import com.steinbergfour.max.model.Track;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ObservableValue;

public class AudioEngine {
    public ObservableValue<Double> getPercentProperty(Track item) {
        return new SimpleObjectProperty<>(0D);
    }
    // todo
}

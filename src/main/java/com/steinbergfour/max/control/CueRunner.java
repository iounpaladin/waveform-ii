package com.steinbergfour.max.control;

import com.steinbergfour.max.Main;
import com.steinbergfour.max.audio.queue.TrackQueue;
import com.steinbergfour.max.model.*;

public class CueRunner {
    private final Show show;
    private final Main main;
    private final TrackQueue queue;

    private CueRunner(Show show, Main main) {
        this.show = show;
        this.main = main;
        this.queue = new TrackQueue();
    }

    public static CueRunner of(Show show, Main main) {
        return new CueRunner(show, main);
    }

    public void acceptControl(ControllerEvent event) {
        // pause/play/stop/go
        if (event == ControllerEvent.GO) {
            var cue = this.main.getController().getSelection();
            if (cue != null) {
                this.trigger(cue);
            }
        } else if (event == ControllerEvent.STOP) {
            this.queue.control(ActionCue.Action.STOP, "*");
        }
    }

    public void run(Hotkey hotkey) {
        for (var cue : show.cues()) {
            if (Hotkey.of(cue.hotkey()).equals(hotkey)) {
                this.trigger(cue);
            }
        }
    }

    public void trigger(Cue c) {
        if (c instanceof ActionCue axn) {
            switch (axn.action()) {
                case FADE:
                    break; // todo
                case SKIP:
                case STOP:
//                case PAUSE:
//                case RESUME:
                    for (var target : axn.targets()) this.queue.control(axn.action(), target);
                    break;
                case PAUSE, RESUME:
                    System.out.println("pausing doesn't work yet"); // todo
                    break;
            }
        } else if (c instanceof AudioCue audio) {
            for (var track : audio.tracks()) {
                if (audio.mode() == AudioCue.Mode.SEQUENCE) {
                    queue.queue(track, audio.filters());
                } else {
                    queue.play(track, audio.filters());
                }
            }
        }
    }
}

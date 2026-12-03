package com.steinbergfour.max.audio.queue;

import com.steinbergfour.max.model.ActionCue;
import com.steinbergfour.max.model.FilterSpec;
import com.steinbergfour.max.model.Track;

import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.stream.Stream;

public class TrackQueue {
    private final Queue<Track> queue;
    private final List<Track> playImmediately;

    public TrackQueue() {
        this.queue = new LinkedBlockingQueue<>();
        this.playImmediately = new LinkedList<>();
        // todo: inform audio engine of changes
        // audio engine should play the top of the queue and everything in playImmediately at the same time, and remove them when done
    }

    public void queue(Track track, List<FilterSpec> filters) {
        Track copy = new Track(
                track.file(),
                track.gain(),
                track.loop(),
                track.delay(),
                track.start(),
                track.end(),
                Stream.concat(
                        track.filters().stream(),
                        filters.stream()
                ).toList()
        );

        this.queue.add(copy);
    }

    public void play(Track track, List<FilterSpec> filters) {
        Track copy = new Track(
                track.file(),
                track.gain(),
                track.loop(),
                track.delay(),
                track.start(),
                track.end(),
                Stream.concat(
                        track.filters().stream(),
                        filters.stream()
                ).toList()
        );

        this.playImmediately.add(copy);
    }

    public void queue(Track track) {
        this.queue(track, List.of());
    }

    public Queue<Track> getQueue() {
        return this.queue;
    }

    public List<Track> getPlayImmediately() {
        return this.playImmediately;
    }

    public void control(ActionCue.Action action, String target) {
        System.out.println(action); // todo
        System.out.println(target);
    }
}

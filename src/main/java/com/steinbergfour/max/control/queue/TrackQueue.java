package com.steinbergfour.max.control.queue;

import com.steinbergfour.max.Main;
import com.steinbergfour.max.model.ActionCue;
import com.steinbergfour.max.model.FilterSpec;
import com.steinbergfour.max.model.Track;

import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import java.io.ByteArrayInputStream;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.stream.Stream;

// this class stores plain data, no audio information
public class TrackQueue {
    private final Queue<Track> queue;
    private final List<Track> playImmediately;
    private final List<Runnable> binds;
    private Main main;

    public TrackQueue(Main main) {
        this.queue = new LinkedBlockingQueue<>();
        this.playImmediately = Collections.synchronizedList(new LinkedList<>());
        this.binds = new LinkedList<>();
        this.main = main;
        // audio engine should play the top of the queue and everything in playImmediately at the same time, and remove them when done
    }

    public void queue(Track track, List<FilterSpec> filters) {
        Track copy = new Track(
                track.file(),
                track.gain,
                track.loop,
                track.delay,
                track.start,
                track.end,
                Stream.concat(
                        track.filters.stream(),
                        filters.stream()
                ).toList()
        );

        this.queue.add(copy);
        this.alertBinds();
    }

    public void playImmediately(Track track, List<FilterSpec> filters) {
        Track copy = new Track(
                track.file(),
                track.gain,
                track.loop,
                track.delay,
                track.start,
                track.end,
                Stream.concat(
                        track.filters.stream(),
                        filters.stream()
                ).toList()
        );

        this.playImmediately.add(copy);
        this.main.getAudioEngine().fafo(copy, this);
        this.alertBinds();
    }

    public List<Track> currentlyUp() {
        return
                Stream.concat(
                        Stream.of(this.queue.peek()),
                        this.playImmediately.stream()
                ).toList();

    }

    public void alertBinds() {
        for (var bind : this.binds) {
            bind.run();
        }
    }

    public void popQueue() {
        this.queue.poll();
        this.alertBinds();
    }

    public Track topQueue() {
        return this.queue.peek();
    }

    public void queue(Track track) {
        this.queue(track, List.of());
    }

    // contract: nobody should EVER be adding elements to our queue this way
    public Queue<Track> getQueue() {
        return this.queue;
    }

    public List<Track> getPlayImmediately() {
        return this.playImmediately;
    }

    public void control(ActionCue.Action action, String target) {
        System.out.println(action); // todo
        System.out.println(target);
        switch(action) {
            case STOP:
                break;
            case SKIP:
                if (target.equals("*")) {
                    this.queue.clear();
                    this.playImmediately.clear();
                } else {
                    Track t = null;
                    for (var track : this.queue) {
                        if(track.file.equals(target)) {
                            t = track;
                            break;
                        }
                    }
                    this.queue.remove(t);
                    t = null;
                    for (var track : this.playImmediately) {
                        if(track.file.equals(target)) {
                            t = track;
                            break;
                        }
                    }
                    this.playImmediately.remove(t);
                }
                break;
            case BREAK:
                for (var track : this.queue) {
                    if (track.file().equals(target)) {
                        track.stopLoop();
                    }
                }
                for (var track : this.playImmediately) {
                    if (track.file().equals(target)) {
                        track.stopLoop();
                    }
                }
                break;
        }
        this.alertBinds();
        // stopping vs skipping:
        // - stopping a track removes it if it is currently playing
        // - stopping a cue
        // - skipping a track removes it everywhere from the queue and nowPlaying
        // - skipping a cue skips all of its tracks no matter what
    }

    public void bindModification(Runnable bind) {
        this.binds.add(bind);
    }
}

package com.steinbergfour.max.audio.engine;

import com.steinbergfour.max.Main;
import com.steinbergfour.max.control.queue.TrackQueue;
import com.steinbergfour.max.model.AudioCue;
import com.steinbergfour.max.model.Show;
import com.steinbergfour.max.model.Track;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ObservableValue;

import javax.sound.sampled.*;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Paths;
import java.rmi.server.ExportException;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.zip.InflaterInputStream;

public class AudioEngine {
    private final Show show;
    private final Main main;

    private final Map<String, byte[]> filenameToPCM;

    private final Map<String, AudioCursor> cursors;

    public static final AudioFormat TARGET_FORMAT = new AudioFormat(
            44100f,
            16,
            2,
            true,
            false
    );

    private long updatedTo = 0L; // measured in ms in real time, i.e. System.currentTimeMilis()

    // if lastConsumed is within LOOKAHEAD of updatedTo,
    // send another LOOKAHEAD worth of data to the stream

    public static long LOOKAHEAD = 100; // ms

    public static long timeToFrames(long milliseconds) {
        return (long) (milliseconds * TARGET_FORMAT.getFrameRate() / 1000);
    }

    public static long framesToTime(long frames) { // in ms
        return (long) (frames * 1000 / TARGET_FORMAT.getFrameRate());
    }

    private SourceDataLine dataline;

    public AudioEngine(Show show, Main main) {
        this.show = show;
        this.main = main;

        this.filenameToPCM = new HashMap<>();
        this.cursors = new HashMap<>();

        try {
            this.dataline = (SourceDataLine) AudioSystem.getLine(
                    new DataLine.Info(SourceDataLine.class, TARGET_FORMAT)
            );
        } catch (LineUnavailableException e) {
            throw new RuntimeException(e);
        }
    }

    public ScheduledExecutorService scheduler;

    public void setup() {
        try {
            this.dataline.open(TARGET_FORMAT);
            this.dataline.start();
//            byte[] buf = new byte[4410 * 4];            // 0.1 s, 44.1 kHz stereo 16-bit
//            for (int i = 0; i < 4410; i++) {
//                short s = (short) (Math.sin(2 * Math.PI * 440 * i / 44100.0) * 8000);
//                buf[i * 4] = (byte) s;
//                buf[i * 4 + 1] = (byte) (s >> 8);   // little-endian
//                buf[i * 4 + 2] = (byte) s;
//                buf[i * 4 + 3] = (byte) (s >> 8);
//            }
//            for (int n = 0; n < 20; n++) dataline.write(buf, 0, buf.length);
        } catch (LineUnavailableException e) {
            e.printStackTrace();
            throw new RuntimeException(e);
        }
        List<Track> totalTracks = new LinkedList<>();
        for (var cue : show.cues()) {
            if (cue instanceof AudioCue ac) {
                totalTracks.addAll(ac.tracks());
            }
        }

        for (var track : totalTracks) {
            if (filenameToPCM.containsKey(track.file())) {
                continue;
            }

            try {
                AudioInputStream ais = AudioSystem.getAudioInputStream(
                        TARGET_FORMAT,
                        AudioSystem.getAudioInputStream(
                                Paths.get(
                                        this.show.production().audioRoot(),
                                        track.file()
                                ).toFile()
                        )
                );

                byte[] data = ais.readAllBytes();

                filenameToPCM.put(track.file(), data);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        scheduler = Executors.newScheduledThreadPool(1);
        scheduler.scheduleAtFixedRate(
                this::loop,
                1,
                10,
                TimeUnit.MILLISECONDS
        );
    }

    public long getLength(String file) { // in frames
        return bytesToFrames(this.filenameToPCM.get(file).length);
    }

    public static long bytesToFrames(long length) {
        return length / TARGET_FORMAT.getFrameSize();
    }

    public static long framesToBytes(long length) {
        return length * TARGET_FORMAT.getFrameSize();
    }

    private TrackQueue getQueue() {
        return this.main.getCueRunner().getQueue();
    }

    private void loop() {
        try {
            long updated = LOOKAHEAD;
            // the way this works is relatively simple
            // we push LOOKAHEAD (100ms) worth of data into the stream
            // and we update the time of updatedTo by 100ms every time we push data
            // if we ever are within 100ms of updatedTo, we push 100ms more of data
            // ensuring that we are always 100-199ms ahead of real time
            if (this.updatedTo - System.currentTimeMillis() < LOOKAHEAD) {
                List<Track> toPlay = new LinkedList<>();
                if (this.getQueue().topQueue() != null) toPlay.add(this.getQueue().topQueue());
                toPlay.addAll(this.getQueue().getPlayImmediately());

                for (var track : toPlay) {
                    if (!this.cursors.containsKey(track.file())) {
                        this.cursors.put(track.file(), new AudioCursor(0L));
                    }
                    var cursor = this.cursors.get(track.file());
                    // todo: this is really bad, we need to combine the data for tracks instead of this absolute
                    // horseshit
                    int offset = (int) framesToBytes(cursor.location);
                    int length = (int) framesToBytes(timeToFrames(LOOKAHEAD));
                    byte[] data = this.filenameToPCM.get(track.file());
                    if (offset + length > data.length) {
                        length = data.length - offset - 1;
                        length = ((int) (length / TARGET_FORMAT.getFrameSize())) * TARGET_FORMAT.getFrameSize();
                        updated = framesToTime(bytesToFrames(length));
                        this.getQueue().popQueue(); // todo: check for looping track
                    }
                    this.dataline.write(
                            data,
                            offset,
                            length
                    );

                    cursor.setLocation(cursor.getLocation() + timeToFrames(updated));
                }

                if (this.updatedTo == 0) {
                    this.updatedTo = System.currentTimeMillis();
                }

                this.updatedTo += updated;
            }
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }

    public ObservableValue<Double> getPercentProperty(Track item) {
        return new SimpleObjectProperty<>(0D);
    }

    public static class AudioCursor {
        private long location;

        public AudioCursor(long loc) {
            this.location = loc;
        }

        public long getLocation() {
            return this.location;
        }

        // all variables are in frames
        public void setLocation(long newLoc) {
            this.location = newLoc;
        }
    }
}

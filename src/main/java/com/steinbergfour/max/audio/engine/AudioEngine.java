package com.steinbergfour.max.audio.engine;

import com.steinbergfour.max.Main;
import com.steinbergfour.max.control.queue.TrackQueue;
import com.steinbergfour.max.model.*;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.ObservableValue;

import javax.sound.sampled.*;
import java.io.ByteArrayInputStream;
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
        // todo: loop is just for the queue
        // add fire-and-forget clips for sfx on top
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
                if (this.getQueue().topQueue() != null) {
                    var track = this.getQueue().topQueue();
                    if (!this.cursors.containsKey(track.file())) {
                        this.cursors.put(track.file(), new AudioCursor(0L));
                    }
                    var cursor = this.cursors.get(track.file());
                    int offset = (int) framesToBytes(cursor.location);
                    int length = (int) framesToBytes(timeToFrames(LOOKAHEAD));
                    byte[] data = this.filenameToPCM.get(track.file());
                    if (offset + length > data.length) {
                        length = data.length - offset - 1;
                        length = ((int) (length / TARGET_FORMAT.getFrameSize())) * TARGET_FORMAT.getFrameSize();
                        updated = framesToTime(bytesToFrames(length));
                        if (track.loop) {
                            this.cursors.remove(track.file());
                        } else {
                            this.getQueue().popQueue();
                        }
                    }

                    byte[] copy = new byte[length];
                    System.arraycopy(data, offset, copy, 0, length);

                    for (var filter : track.filters) {
                        if (filter.isPresetRef()) {
                            for (var f2 : this.show.filterPresets().get(filter.preset())) {
                                copy = this.apply(copy, length, f2, offset, data.length);
                            }
                        } else {
                            // apply here
                            copy = this.apply(copy, length, filter, offset, data.length);
                        }
                    }
                    this.dataline.write(
                            copy,
                            0,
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

    public void fafo(Track copy, TrackQueue queue) {
        try {
            Clip c = AudioSystem.getClip();
            c.addLineListener(
                    (event -> {
                        if (event.getType() == LineEvent.Type.STOP) {
                            queue.getPlayImmediately().remove(copy);
                            queue.alertBinds();
                            c.close();
                        }
                    })
            );
            byte[] data = this.filenameToPCM.get(copy.file);
            c.open(
                    new AudioInputStream(
                            new ByteArrayInputStream(data),
                            TARGET_FORMAT,
                            data.length
                    )
            );
            c.start();
        } catch (Exception e) {
            // ignore
            e.printStackTrace();
        }
    }

    public static record StereoData(short[] left, short[] right) {}

    /*
     *             float cursor = (float) (idx - startingPosition) / (endingPosition - startingPosition);
     *             float currentValue = this.interpolate(this.startValue, this.endValue, cursor);
     *
     *             // switch on this.keyframe
     *             short newLeft = (short) (left * currentValue);
     *             short newRight = (short) (right * currentValue);
     *
     *             input[idx] = (byte) (newLeft & 0xFF);
     *             input[idx + 1] = (byte) ((newLeft >> 8) & 0xFF);
     *             input[idx + 2] = (byte) (newRight & 0xFF);
     *             input[idx + 3] = (byte) ((newRight >> 8) & 0xFF);
     */

    public static StereoData framesToShorts(byte[] data) {
        short[] left = new short[data.length / 4];
        short[] right = new short[data.length / 4];
        for (int idx = 0; idx + 3 < data.length; idx += 4) { // stereo, 2 bytes per frame per channel
            // little endian
            left[idx / 4] = (short) ((data[idx] & 0xFF) | ((data[idx + 1] & 0xFF) << 8));
            right[idx / 4] = (short) ((data[idx + 2] & 0xFF) | ((data[idx + 3] & 0xFF) << 8));
        }

        return new StereoData(left, right);
    }

    public static byte[] shortsToFrames(StereoData data) {
        byte[] out = new byte[data.left.length * 4];
        for (int idx = 0; idx + 3 < out.length; idx += 4) { // stereo, 2 bytes per frame per channel
            out[idx] = (byte) (data.left[idx / 4] & 0xFF);
            out[idx + 1] = (byte) ((data.left[idx / 4] >> 8) & 0xFF);
            out[idx + 2] = (byte) (data.right[idx / 4] & 0xFF);
            out[idx + 3] = (byte) ((data.right[idx / 4] >> 8) & 0xFF);
        }

        return out;
    }

    private byte[] apply(byte[] data, int length, FilterSpec filter, int bytesIntoTrack, int fullLength) {
        var shorts = framesToShorts(data);
        short[] left = shorts.left();
        short[] right = shorts.right();

        switch (filter.type()) { // todo: implement
            case PEAK:
                break;
            case FADER:
                var start = parseKeyframe(filter.startKey());
                var end = parseKeyframe(filter.endKey());
                int startingPosition = start.toIndex(fullLength);
                int endingPosition = end.toIndex(fullLength);
//                if (startingPosition < 0 || endingPosition < 0) return shortsToFrames(new StereoData(left, right));
//                for (int idx = 4 * (int) Math.ceil(startingPosition / 4.0d); idx + 3 < Math.min(length, endingPosition); idx += 4) {
//                    float cursor = (float) (idx - startingPosition) / (endingPosition - startingPosition);
//                    double currentValue = interpolate(filter.startValue(), filter.endValue(), filter.fadeType(), cursor);
//                    System.out.println(currentValue);
//                    // switch on this.keyframe
//                    System.out.println(left[idx / 4]);
//                    left[idx / 4] = (short) (left[idx / 4] * currentValue);
//                    System.out.println(left[idx / 4]);
//                    right[idx / 4] = (short) (right[idx / 4] * currentValue);
//                }
                for (int idx = 0; idx < left.length; idx++) {
                    int bytePosition = bytesIntoTrack + 4 * idx;

                    if (bytePosition >= startingPosition && bytePosition <= endingPosition) {
                        float cursor = (float) (endingPosition - bytePosition) / (endingPosition - startingPosition);

                        double value = interpolate(filter.startValue(), filter.endValue(), filter.fadeType(), cursor);

                        left[idx] = (short) (left[idx] * value);
                        right[idx] = (short) (right[idx] * value);
                    }
                }

                break;

            case NOTCH:
                break;
            case LOWPASS:
                break;
            case HIGHPASS:
                break;
            case LOWSHELF:
                break;
            case HIGHSHELF:
                break;
        }

        return shortsToFrames(new StereoData(left, right));
    }

    public static double interpolate(double a, double b, ActionParams.Curve curve, float cursor) {
        double c2 = switch(curve) {
            case LINEAR -> cursor;
            case LOG -> cursor; // todo
            case CUBIC -> Math.pow(cursor, 3);
        };
        return c2 * b + (1 - c2) * a;
    }

    public static record Key(int position, boolean fromEnd) {
    public int toIndex(int length) {
        return this.fromEnd ? length - position - 1 : position;
    }
}

    public static Key parseKeyframe(String inp) {
        int number;
        boolean fromEnd;
        if (inp.startsWith("-")) {
            number = Integer.parseInt(inp.substring(1));
            fromEnd = true;
        } else {
            number = Integer.parseInt(inp);
            fromEnd = false;
        }

        float numberInSeconds = ((float) number) / 1000.0f;
        float frames = TARGET_FORMAT.getSampleRate() * numberInSeconds * TARGET_FORMAT.getFrameSize();
        return new Key(Math.round(frames), fromEnd);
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

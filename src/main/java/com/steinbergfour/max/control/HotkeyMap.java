package com.steinbergfour.max.control;

import com.steinbergfour.max.model.Hotkey;
import com.steinbergfour.max.model.Show;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

public class HotkeyMap {
    private final Show show;
    private final CueRunner runner;
    private Map<KeyCode, Boolean> modifiers;

    private HotkeyMap(Show show, CueRunner runner) {
        this.show = show;
        this.runner = runner;
        this.modifiers = new HashMap<>();
        this.modifiers.put(KeyCode.CONTROL, false);
        this.modifiers.put(KeyCode.SHIFT, false);
        this.modifiers.put(KeyCode.ALT, false);
        this.modifiers.put(KeyCode.WINDOWS, false);
    }

    public static String formatHotkey(Hotkey hotkey) {
        return hotkey.toString();
    }

    public static String formatHotkey(String hotkey) {
        return Hotkey.of(hotkey).toString();
    }

    public static String formatModifiers(KeyCode code, Map<KeyCode, Boolean> modifiers) {
//        String mods = modifiers
//                .entrySet()
//                .stream()
//                .map(entry -> entry.getValue() ? entry.getKey().toString() : "")
//                .filter(s -> !s.isEmpty())
//                .collect(Collectors.joining("+"));
//        return mods + (mods.isEmpty() ? "" : "+") + code.toString();
        return toHotkey(code, modifiers).toString();
    }

    public static Hotkey toHotkey(KeyCode code, Map<KeyCode, Boolean> modifiers) {
        return new Hotkey(code.toString(), modifiers.get(KeyCode.SHIFT), modifiers.get(KeyCode.CONTROL), modifiers.get(KeyCode.ALT));
    }

    public static HotkeyMap of(Show show, CueRunner cueRunner) {
        HotkeyMap hotkeyMap = new HotkeyMap(show, cueRunner);
        return hotkeyMap;
    }

    public void process(KeyEvent event) {
        if (event.getEventType().equals(KeyEvent.KEY_PRESSED)) {
            if (this.modifiers.containsKey(event.getCode())) {
                this.modifiers.put(event.getCode(), true);
            } else {
                this.runner.run(toHotkey(event.getCode(), this.modifiers));
            }
        } else {
            // key released, we only care about this for modifier keys
            if (this.modifiers.containsKey(event.getCode())) {
                this.modifiers.put(event.getCode(), false);
            }
        }
    }
}

package com.steinbergfour.max.communication;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.function.BiConsumer;

public class OmnidirectionalPubSub<T> {
    private final List<BiConsumer<T, Object[]>> peers;

    public int subscribe(BiConsumer<T, Object[]> peer) {
        this.peers.add(peer);
        return peers.size() - 1;
    }

    public void publish(T event, Object[] data, int source) {
        for (int i = 0; i < this.peers.size(); i++) {
            if (i != source) {
                this.peers.get(i).accept(event, data);
            }
        }
    }

    public OmnidirectionalPubSub() {
        this.peers = new ArrayList<>();
    }
}

package com.abyssalvoyage.client;

import com.abyssalvoyage.network.FishingStatePacket;

public final class ClientFishingState {
    private static FishingStatePacket current = new FishingStatePacket(false, 0, 0, "", "", 0xFFFFFFFF, 0);

    private ClientFishingState() {}

    public static FishingStatePacket get() {
        return current;
    }

    public static void update(FishingStatePacket pkt) {
        if (pkt != null) {
            current = pkt;
        }
    }
}

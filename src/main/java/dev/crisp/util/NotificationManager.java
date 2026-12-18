package dev.crisp.util;

import dev.crisp.client.FourCrispClient;

public final class NotificationManager {
    private NotificationManager() {}

    public static void push(String title, String message) {
        FourCrispClient.getInstance().getHudManager().showNotification(title + ": " + message);
    }
}

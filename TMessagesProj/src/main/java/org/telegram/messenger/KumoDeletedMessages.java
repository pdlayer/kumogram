package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;

/**
 * Remembers which messages were deleted by others while "save deleted messages" is on.
 * The messages themselves stay in the local database; only their ids are kept here so
 * the chat can mark them. Ids are stored per account and per channel (0 = private chats
 * and basic groups, whose message ids are unique per account).
 */
public class KumoDeletedMessages {

    private static final HashMap<String, HashSet<Integer>> cache = new HashMap<>();

    private static SharedPreferences prefs(int account) {
        return ApplicationLoader.applicationContext.getSharedPreferences("kumo_deleted_" + account, Context.MODE_PRIVATE);
    }

    private static HashSet<Integer> get(int account, long channelId) {
        String cacheKey = account + ":" + channelId;
        HashSet<Integer> set = cache.get(cacheKey);
        if (set == null) {
            set = new HashSet<>();
            String raw = prefs(account).getString("c" + channelId, "");
            for (String part : raw.split(",")) {
                if (part.isEmpty()) {
                    continue;
                }
                try {
                    set.add(Integer.parseInt(part));
                } catch (NumberFormatException ignore) {
                }
            }
            cache.put(cacheKey, set);
        }
        return set;
    }

    public static void markDeleted(int account, long channelId, ArrayList<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        String joined;
        synchronized (KumoDeletedMessages.class) {
            HashSet<Integer> set = get(account, channelId);
            set.addAll(ids);
            StringBuilder builder = new StringBuilder();
            for (Integer id : set) {
                if (builder.length() > 0) {
                    builder.append(',');
                }
                builder.append(id);
            }
            joined = builder.toString();
        }
        prefs(account).edit().putString("c" + channelId, joined).apply();
        ArrayList<Integer> copy = new ArrayList<>(ids);
        AndroidUtilities.runOnUIThread(() -> NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.kumoMessagesMarkedDeleted, channelId, copy));
    }

    public static boolean isDeleted(MessageObject messageObject) {
        if (messageObject == null || messageObject.messageOwner == null || messageObject.scheduled || messageObject.getId() <= 0) {
            return false;
        }
        long channelId = messageObject.messageOwner.peer_id != null ? messageObject.messageOwner.peer_id.channel_id : 0;
        synchronized (KumoDeletedMessages.class) {
            return get(messageObject.currentAccount, channelId).contains(messageObject.getId());
        }
    }

    public static void clear(int account) {
        synchronized (KumoDeletedMessages.class) {
            cache.keySet().removeIf(key -> key.startsWith(account + ":"));
        }
        prefs(account).edit().clear().apply();
    }
}

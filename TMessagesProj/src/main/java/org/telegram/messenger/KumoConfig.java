package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.tgnet.tl.TL_stories;

import java.util.Locale;

public final class KumoConfig {
    private static final String PREFS_NAME = "kumogram_config";

    private static final String KEY_GHOST_MODE = "ghost_mode_enabled";
    private static final String KEY_GHOST_DONT_READ_MESSAGES = "ghost_dont_read_messages";
    private static final String KEY_GHOST_DONT_READ_STORIES = "ghost_dont_read_stories";
    private static final String KEY_GHOST_DONT_SEND_TYPING = "ghost_dont_send_typing";
    private static final String KEY_GHOST_DONT_SEND_ONLINE = "ghost_dont_send_online";
    private static final String KEY_SECRET_STEP = "secret_step";
    private static final String KEY_SECRET_UNLOCKED = "secret_unlocked";

    // Secret ritual, in order: spin around, tell mom you love her,
    // hop 20 times, then look under the pillow (long-press the logo).
    public static final int SECRET_STEP_SPIN = 0;
    public static final int SECRET_STEP_MOM = 1;
    public static final int SECRET_STEP_JUMPS = 2;
    public static final int SECRET_STEP_PILLOW = 3;

    private static volatile boolean loaded;
    private static boolean ghostModeEnabled;
    private static boolean ghostDontReadMessages = true;
    private static boolean ghostDontReadStories = true;
    private static boolean ghostDontSendTyping = true;
    private static boolean ghostDontSendOnline = true;
    private static int secretStep;
    private static boolean secretUnlocked;

    private KumoConfig() {
    }

    private static SharedPreferences getPrefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static void ensureLoaded() {
        if (loaded || ApplicationLoader.applicationContext == null) {
            return;
        }
        synchronized (KumoConfig.class) {
            if (loaded || ApplicationLoader.applicationContext == null) {
                return;
            }
            SharedPreferences prefs = getPrefs();
            ghostModeEnabled = prefs.getBoolean(KEY_GHOST_MODE, false);
            ghostDontReadMessages = prefs.getBoolean(KEY_GHOST_DONT_READ_MESSAGES, true);
            ghostDontReadStories = prefs.getBoolean(KEY_GHOST_DONT_READ_STORIES, true);
            ghostDontSendTyping = prefs.getBoolean(KEY_GHOST_DONT_SEND_TYPING, true);
            ghostDontSendOnline = prefs.getBoolean(KEY_GHOST_DONT_SEND_ONLINE, true);
            secretStep = prefs.getInt(KEY_SECRET_STEP, SECRET_STEP_SPIN);
            secretUnlocked = prefs.getBoolean(KEY_SECRET_UNLOCKED, false);
            loaded = true;
        }
    }

    public static boolean isGhostModeEnabled() {
        ensureLoaded();
        return ghostModeEnabled;
    }

    public static void setGhostModeEnabled(boolean enabled) {
        ensureLoaded();
        ghostModeEnabled = enabled;
        getPrefs().edit().putBoolean(KEY_GHOST_MODE, enabled).apply();
    }

    public static boolean isGhostDontReadMessages() {
        ensureLoaded();
        return ghostDontReadMessages;
    }

    public static void setGhostDontReadMessages(boolean enabled) {
        ensureLoaded();
        ghostDontReadMessages = enabled;
        getPrefs().edit().putBoolean(KEY_GHOST_DONT_READ_MESSAGES, enabled).apply();
    }

    public static boolean isGhostDontReadStories() {
        ensureLoaded();
        return ghostDontReadStories;
    }

    public static void setGhostDontReadStories(boolean enabled) {
        ensureLoaded();
        ghostDontReadStories = enabled;
        getPrefs().edit().putBoolean(KEY_GHOST_DONT_READ_STORIES, enabled).apply();
    }

    public static boolean isGhostDontSendTyping() {
        ensureLoaded();
        return ghostDontSendTyping;
    }

    public static void setGhostDontSendTyping(boolean enabled) {
        ensureLoaded();
        ghostDontSendTyping = enabled;
        getPrefs().edit().putBoolean(KEY_GHOST_DONT_SEND_TYPING, enabled).apply();
    }

    public static boolean isGhostDontSendOnline() {
        ensureLoaded();
        return ghostDontSendOnline;
    }

    public static void setGhostDontSendOnline(boolean enabled) {
        ensureLoaded();
        ghostDontSendOnline = enabled;
        getPrefs().edit().putBoolean(KEY_GHOST_DONT_SEND_ONLINE, enabled).apply();
    }

    public static boolean isSecretUnlocked() {
        ensureLoaded();
        return secretUnlocked;
    }

    public static int getSecretStep() {
        ensureLoaded();
        return secretStep;
    }

    /**
     * Moves the secret ritual forward only when {@code expectedStep} is the current step.
     * Returns true when the step was accepted.
     */
    public static synchronized boolean advanceSecretStep(int expectedStep) {
        ensureLoaded();
        if (secretUnlocked || secretStep != expectedStep) {
            return false;
        }
        if (expectedStep >= SECRET_STEP_PILLOW) {
            secretUnlocked = true;
            secretStep = SECRET_STEP_SPIN;
        } else {
            secretStep = expectedStep + 1;
        }
        getPrefs().edit()
            .putInt(KEY_SECRET_STEP, secretStep)
            .putBoolean(KEY_SECRET_UNLOCKED, secretUnlocked)
            .apply();
        return true;
    }

    /** Hides the secret section again. Feature settings are kept. */
    public static synchronized void lockSecret() {
        ensureLoaded();
        secretUnlocked = false;
        secretStep = SECRET_STEP_SPIN;
        getPrefs().edit()
            .putInt(KEY_SECRET_STEP, secretStep)
            .putBoolean(KEY_SECRET_UNLOCKED, false)
            .apply();
    }

    /** Called for every outgoing text message; completes the "tell mom" step. */
    public static void onOutgoingTextMessage(int account, long dialogId, CharSequence text) {
        if (text == null || dialogId <= 0 || isSecretUnlocked() || getSecretStep() != SECRET_STEP_MOM) {
            return;
        }
        String normalized = text.toString().toLowerCase(Locale.ROOT).replace('\u0451', '\u0435');
        if (!normalized.contains("\u044f \u0442\u0435\u0431\u044f \u043b\u044e\u0431\u043b\u044e") && !normalized.contains("i love you")) {
            return;
        }
        TLRPC.User user = MessagesController.getInstance(account).getUser(dialogId);
        if (user == null || user.bot || UserObject.isUserSelf(user)) {
            return;
        }
        String name = ((user.first_name != null ? user.first_name : "") + " " + (user.last_name != null ? user.last_name : "")).toLowerCase(Locale.ROOT);
        if (isMomName(name)) {
            advanceSecretStep(SECRET_STEP_MOM);
        }
    }

    private static boolean isMomName(String name) {
        for (String word : name.split("[^\\p{L}]+")) {
            if (word.isEmpty()) {
                continue;
            }
            // \u043c\u0430\u043c = "мам" (мама, мамочка, мамуля), \u0430\u043d\u0430 = "ана" (kazakh)
            if (word.startsWith("\u043c\u0430\u043c") || word.startsWith("mom") || word.startsWith("mam") || word.startsWith("mum")
                || word.equals("mother") || word.equals("\u0430\u043d\u0430") || word.equals("\u0430\u043d\u0430\u043c") || word.equals("\u0430\u043d\u0430\u0448\u044b\u043c")) {
                return true;
            }
        }
        return false;
    }

    public static boolean shouldDropOutgoingRequest(TLObject object) {
        if (!isGhostModeEnabled() || object == null) {
            return false;
        }
        if (ghostDontReadMessages && (
            object instanceof TLRPC.TL_messages_readHistory ||
            object instanceof TLRPC.TL_channels_readHistory ||
            object instanceof TLRPC.TL_messages_readEncryptedHistory ||
            object instanceof TLRPC.TL_messages_readMessageContents ||
            object instanceof TLRPC.TL_messages_readDiscussion
        )) {
            return true;
        }
        if (ghostDontReadStories && object instanceof TL_stories.TL_stories_readStories) {
            return true;
        }
        if (ghostDontSendTyping && (
            object instanceof TLRPC.TL_messages_setTyping ||
            object instanceof TLRPC.TL_messages_setEncryptedTyping
        )) {
            return true;
        }
        if (ghostDontSendOnline && object instanceof TL_account.updateStatus) {
            TL_account.updateStatus req = (TL_account.updateStatus) object;
            if (!req.offline) {
                req.offline = true;
            }
        }
        return false;
    }
}

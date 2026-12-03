package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.tgnet.tl.TL_stories;

public final class KumoConfig {
    private static final String PREFS_NAME = "kumogram_config";

    private static final String KEY_GHOST_MODE = "ghost_mode_enabled";
    private static final String KEY_GHOST_DONT_READ_MESSAGES = "ghost_dont_read_messages";
    private static final String KEY_GHOST_DONT_READ_STORIES = "ghost_dont_read_stories";
    private static final String KEY_GHOST_DONT_SEND_TYPING = "ghost_dont_send_typing";
    private static final String KEY_GHOST_DONT_SEND_ONLINE = "ghost_dont_send_online";
    private static final String KEY_SECRET_UNLOCKED = "secret_unlocked";
    private static final String KEY_HIDE_SPONSORED = "hide_sponsored";
    private static final String KEY_ALLOW_PROTECTED_CONTENT = "allow_protected_content";
    private static final String KEY_LOCAL_PREMIUM = "local_premium";
    private static final String KEY_SAVE_DELETED = "save_deleted";
    private static final String KEY_DISABLE_DOUBLE_TAP = "disable_double_tap";
    private static final String KEY_TIME_WITH_SECONDS = "time_with_seconds";

    private static volatile boolean loaded;
    private static boolean ghostModeEnabled;
    private static boolean ghostDontReadMessages = true;
    private static boolean ghostDontReadStories = true;
    private static boolean ghostDontSendTyping = true;
    private static boolean ghostDontSendOnline = true;
    private static boolean secretUnlocked;
    private static boolean hideSponsored;
    private static boolean allowProtectedContent;
    private static boolean localPremium;
    private static boolean saveDeleted;
    private static boolean disableDoubleTap;
    private static boolean timeWithSeconds;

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
            secretUnlocked = prefs.getBoolean(KEY_SECRET_UNLOCKED, false);
            hideSponsored = prefs.getBoolean(KEY_HIDE_SPONSORED, false);
            allowProtectedContent = prefs.getBoolean(KEY_ALLOW_PROTECTED_CONTENT, false);
            localPremium = prefs.getBoolean(KEY_LOCAL_PREMIUM, false);
            saveDeleted = prefs.getBoolean(KEY_SAVE_DELETED, false);
            disableDoubleTap = prefs.getBoolean(KEY_DISABLE_DOUBLE_TAP, false);
            timeWithSeconds = prefs.getBoolean(KEY_TIME_WITH_SECONDS, false);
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

    /** The hidden section is revealed by long-pressing the KumoGram logo. */
    public static boolean isSecretUnlocked() {
        ensureLoaded();
        return secretUnlocked;
    }

    public static void setSecretUnlocked(boolean unlocked) {
        ensureLoaded();
        secretUnlocked = unlocked;
        getPrefs().edit().putBoolean(KEY_SECRET_UNLOCKED, unlocked).apply();
    }

    public static boolean isHideSponsored() {
        ensureLoaded();
        return hideSponsored;
    }

    public static void setHideSponsored(boolean enabled) {
        ensureLoaded();
        hideSponsored = enabled;
        getPrefs().edit().putBoolean(KEY_HIDE_SPONSORED, enabled).apply();
    }

    public static boolean isAllowProtectedContent() {
        ensureLoaded();
        return allowProtectedContent;
    }

    public static void setAllowProtectedContent(boolean enabled) {
        ensureLoaded();
        allowProtectedContent = enabled;
        getPrefs().edit().putBoolean(KEY_ALLOW_PROTECTED_CONTENT, enabled).apply();
    }

    /** Client-side Telegram Premium: unlocks Premium UI on this device only. */
    public static boolean isLocalPremium() {
        ensureLoaded();
        return localPremium;
    }

    public static void setLocalPremium(boolean enabled) {
        ensureLoaded();
        localPremium = enabled;
        getPrefs().edit().putBoolean(KEY_LOCAL_PREMIUM, enabled).apply();
    }

    /** Keep messages that others delete; they stay in the chat marked as deleted. */
    public static boolean isSaveDeleted() {
        ensureLoaded();
        return saveDeleted;
    }

    public static void setSaveDeleted(boolean enabled) {
        ensureLoaded();
        saveDeleted = enabled;
        getPrefs().edit().putBoolean(KEY_SAVE_DELETED, enabled).apply();
    }

    public static boolean isDisableDoubleTap() {
        ensureLoaded();
        return disableDoubleTap;
    }

    public static void setDisableDoubleTap(boolean enabled) {
        ensureLoaded();
        disableDoubleTap = enabled;
        getPrefs().edit().putBoolean(KEY_DISABLE_DOUBLE_TAP, enabled).apply();
    }

    public static boolean isTimeWithSeconds() {
        ensureLoaded();
        return timeWithSeconds;
    }

    public static void setTimeWithSeconds(boolean enabled) {
        ensureLoaded();
        timeWithSeconds = enabled;
        getPrefs().edit().putBoolean(KEY_TIME_WITH_SECONDS, enabled).apply();
    }

    // ---- Simple feature flags (read straight from preferences, which Android caches in memory) ----

    public static final String FLAG_NO_ROUNDING = "no_rounding";
    public static final String FLAG_SPEED_BOOST = "speed_boost";
    public static final String FLAG_HIDE_PHONE = "hide_phone";
    public static final String FLAG_SHOW_ID_DC = "show_id_dc";
    public static final String FLAG_CALCULATOR = "calculator";

    public static boolean getFlag(String key) {
        return getPrefs().getBoolean(key, false);
    }

    public static void setFlag(String key, boolean enabled) {
        getPrefs().edit().putBoolean(key, enabled).apply();
    }

    public static boolean isNoRounding() {
        return getFlag(FLAG_NO_ROUNDING);
    }

    public static boolean isSpeedBoost() {
        return getFlag(FLAG_SPEED_BOOST);
    }

    public static boolean isHidePhone() {
        return getFlag(FLAG_HIDE_PHONE);
    }

    public static boolean isShowIdDc() {
        return getFlag(FLAG_SHOW_ID_DC);
    }

    public static boolean isCalculator() {
        return getFlag(FLAG_CALCULATOR);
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

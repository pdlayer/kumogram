package org.telegram.messenger;

import android.text.TextUtils;

import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;

/**
 * AyuGram-style forwarding for protected content.
 *
 * The server rejects messages.forwardMessages for chats with content protection
 * (CHAT_FORWARDS_RESTRICTED), so each message is copied instead: text is sent as a
 * new message, media is downloaded and uploaded again. Copies have no
 * "Forwarded from" header.
 */
public class KumoForwardHelper implements NotificationCenter.NotificationCenterDelegate {

    private static final long DOWNLOAD_TIMEOUT_MS = 5 * 60 * 1000;

    private final int account;
    private final ArrayList<MessageObject> messages;
    private final long peer;
    private final MessageObject replyToTopMsg;
    private final boolean hideCaption;
    private final boolean notify;
    private final int scheduleDate;

    private final HashSet<String> pendingDownloads = new HashSet<>();
    private final HashMap<String, File> loadedFiles = new HashMap<>();
    private final HashMap<MessageObject, File> sendFiles = new HashMap<>();
    private boolean finished;
    private final Runnable timeoutRunnable = this::onDownloadsDone;

    public static boolean shouldCopy(int account, ArrayList<MessageObject> messages) {
        if (!KumoConfig.isAllowProtectedContent() || messages == null) {
            return false;
        }
        for (int i = 0; i < messages.size(); i++) {
            if (isProtected(account, messages.get(i))) {
                return true;
            }
        }
        return false;
    }

    /** Reads raw protection flags, because isChatNoForwards is overridden by KumoConfig. */
    public static boolean isProtected(int account, MessageObject messageObject) {
        if (messageObject == null || messageObject.messageOwner == null) {
            return false;
        }
        if (messageObject.messageOwner.noforwards) {
            return true;
        }
        MessagesController controller = MessagesController.getInstance(account);
        long dialogId = messageObject.getDialogId();
        if (dialogId < 0) {
            TLRPC.Chat chat = controller.getChat(-dialogId);
            if (chat != null && chat.migrated_to != null) {
                TLRPC.Chat migratedTo = controller.getChat(chat.migrated_to.channel_id);
                if (migratedTo != null) {
                    chat = migratedTo;
                }
            }
            return chat != null && chat.noforwards;
        }
        TLRPC.UserFull userFull = controller.getUserFull(dialogId);
        return userFull != null && (userFull.noforwards_peer_enabled || userFull.noforwards_my_enabled);
    }

    public static void copy(int account, ArrayList<MessageObject> messages, long peer, MessageObject replyToTopMsg, boolean hideCaption, boolean notify, int scheduleDate) {
        ArrayList<MessageObject> ordered = new ArrayList<>(messages);
        ordered.sort((a, b) -> Integer.compare(a.getId(), b.getId()));
        new KumoForwardHelper(account, ordered, peer, replyToTopMsg, hideCaption, notify, scheduleDate).start();
    }

    private KumoForwardHelper(int account, ArrayList<MessageObject> messages, long peer, MessageObject replyToTopMsg, boolean hideCaption, boolean notify, int scheduleDate) {
        this.account = account;
        this.messages = messages;
        this.peer = peer;
        this.replyToTopMsg = replyToTopMsg;
        this.hideCaption = hideCaption;
        this.notify = notify;
        this.scheduleDate = scheduleDate;
    }

    // ---- Phase 1: make sure every media file is on disk ----

    private void start() {
        FileLoader fileLoader = FileLoader.getInstance(account);
        for (int i = 0; i < messages.size(); i++) {
            MessageObject msg = messages.get(i);
            if (!needsUpload(msg)) {
                continue;
            }
            File file = findLocalFile(msg);
            if (file != null) {
                loadedFiles.put(msg.getFileName(), file);
                continue;
            }
            String fileName = msg.getFileName();
            if (TextUtils.isEmpty(fileName) || pendingDownloads.contains(fileName)) {
                continue;
            }
            pendingDownloads.add(fileName);
            if (msg.isPhoto()) {
                TLRPC.PhotoSize size = FileLoader.getClosestPhotoSizeWithSize(msg.photoThumbs, AndroidUtilities.getPhotoSize());
                fileLoader.loadFile(ImageLocation.getForObject(size, msg.photoThumbsObject), msg, "jpg", FileLoader.PRIORITY_HIGH, 0);
            } else {
                fileLoader.loadFile(msg.getDocument(), msg, FileLoader.PRIORITY_HIGH, 0);
            }
        }
        if (pendingDownloads.isEmpty()) {
            onDownloadsDone();
            return;
        }
        NotificationCenter center = NotificationCenter.getInstance(account);
        center.addObserver(this, NotificationCenter.fileLoaded);
        center.addObserver(this, NotificationCenter.fileLoadFailed);
        AndroidUtilities.runOnUIThread(timeoutRunnable, DOWNLOAD_TIMEOUT_MS);
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (finished || args.length == 0 || !(args[0] instanceof String)) {
            return;
        }
        String fileName = (String) args[0];
        if (!pendingDownloads.remove(fileName)) {
            return;
        }
        if (id == NotificationCenter.fileLoaded && args.length > 1 && args[1] instanceof File) {
            loadedFiles.put(fileName, (File) args[1]);
        }
        if (pendingDownloads.isEmpty()) {
            onDownloadsDone();
        }
    }

    private void onDownloadsDone() {
        if (finished) {
            return;
        }
        finished = true;
        AndroidUtilities.cancelRunOnUIThread(timeoutRunnable);
        NotificationCenter center = NotificationCenter.getInstance(account);
        center.removeObserver(this, NotificationCenter.fileLoaded);
        center.removeObserver(this, NotificationCenter.fileLoadFailed);
        // Copy documents under their original names off the UI thread, then send in order.
        Utilities.globalQueue.postRunnable(() -> {
            for (int i = 0; i < messages.size(); i++) {
                MessageObject msg = messages.get(i);
                if (!needsUpload(msg)) {
                    continue;
                }
                File file = loadedFiles.get(msg.getFileName());
                if (file == null || !file.exists()) {
                    file = findLocalFile(msg);
                }
                if (file == null) {
                    continue;
                }
                if (!msg.isPhoto() && !isVideo(msg)) {
                    file = withOriginalName(msg, file);
                }
                sendFiles.put(msg, file);
            }
            AndroidUtilities.runOnUIThread(this::sendAll);
        });
    }

    // ---- Phase 2: send copies in the original order ----

    private void sendAll() {
        int i = 0;
        while (i < messages.size()) {
            MessageObject msg = messages.get(i);
            if (msg.isAnyKindOfSticker()) {
                sendSticker(msg);
                i++;
            } else if (needsUpload(msg)) {
                ArrayList<MessageObject> run = new ArrayList<>();
                run.add(msg);
                boolean visual = msg.isPhoto() || isVideo(msg);
                long groupId = msg.getGroupId();
                int j = i + 1;
                while (groupId != 0 && j < messages.size()) {
                    MessageObject next = messages.get(j);
                    if (next.getGroupId() != groupId || !needsUpload(next) || (next.isPhoto() || isVideo(next)) != visual) {
                        break;
                    }
                    run.add(next);
                    j++;
                }
                sendMedia(run, !visual);
                i = j;
            } else {
                sendText(msg);
                i++;
            }
        }
    }

    private void sendText(MessageObject msg) {
        String text = msg.messageOwner.message;
        if (TextUtils.isEmpty(text)) {
            return;
        }
        ArrayList<TLRPC.MessageEntity> entities = msg.messageOwner.entities;
        boolean searchLinks = MessageObject.getMedia(msg.messageOwner) instanceof TLRPC.TL_messageMediaWebPage;
        SendMessagesHelper.SendMessageParams params = SendMessagesHelper.SendMessageParams.of(text, peer, replyToTopMsg, replyToTopMsg, null, searchLinks, entities, null, null, notify, scheduleDate, 0, null, false);
        SendMessagesHelper.kumoPostToMediaQueue(() -> AndroidUtilities.runOnUIThread(() -> SendMessagesHelper.getInstance(account).sendMessage(params)));
    }

    private void sendSticker(MessageObject msg) {
        TLRPC.Document document = msg.getDocument();
        if (!(document instanceof TLRPC.TL_document)) {
            return;
        }
        SendMessagesHelper.SendMessageParams params = SendMessagesHelper.SendMessageParams.of((TLRPC.TL_document) document, null, null, peer, replyToTopMsg, replyToTopMsg, null, null, null, null, notify, scheduleDate, 0, 0, null, null, false);
        SendMessagesHelper.kumoPostToMediaQueue(() -> AndroidUtilities.runOnUIThread(() -> SendMessagesHelper.getInstance(account).sendMessage(params)));
    }

    private void sendMedia(ArrayList<MessageObject> run, boolean forceDocument) {
        ArrayList<SendMessagesHelper.SendingMediaInfo> infos = new ArrayList<>();
        for (int k = 0; k < run.size(); k++) {
            MessageObject msg = run.get(k);
            File file = sendFiles.get(msg);
            if (file == null) {
                // Download failed: keep at least the caption.
                sendText(msg);
                continue;
            }
            SendMessagesHelper.SendingMediaInfo info = new SendMessagesHelper.SendingMediaInfo();
            info.path = file.getAbsolutePath();
            info.isVideo = isVideo(msg);
            if (!hideCaption && !TextUtils.isEmpty(msg.messageOwner.message)) {
                info.caption = msg.messageOwner.message;
                info.entities = msg.messageOwner.entities;
            }
            infos.add(info);
        }
        if (infos.isEmpty()) {
            return;
        }
        SendMessagesHelper.prepareSendingMedia(AccountInstance.getInstance(account), infos, peer, replyToTopMsg, replyToTopMsg, null, null,
            forceDocument, infos.size() > 1, null, notify, scheduleDate, 0, 0, false, null, null, 0, false, 0, 0, null);
    }

    // ---- helpers ----

    private static boolean needsUpload(MessageObject msg) {
        if (msg.isAnyKindOfSticker()) {
            return false;
        }
        TLRPC.MessageMedia media = MessageObject.getMedia(msg.messageOwner);
        return media instanceof TLRPC.TL_messageMediaPhoto && msg.isPhoto()
            || media instanceof TLRPC.TL_messageMediaDocument && msg.getDocument() != null;
    }

    private static boolean isVideo(MessageObject msg) {
        return msg.isVideo() && !msg.isRoundVideo() && !msg.isGif();
    }

    private File findLocalFile(MessageObject msg) {
        FileLoader fileLoader = FileLoader.getInstance(account);
        File file = fileLoader.getPathToMessage(msg.messageOwner);
        if (file != null && file.exists() && file.length() > 0) {
            return file;
        }
        file = fileLoader.getPathToMessage(msg.messageOwner, true, true);
        if (file != null && file.exists() && file.length() > 0) {
            return file;
        }
        return null;
    }

    /** Uploads would otherwise get the cache file name (e.g. "-1234_5678.pdf"). */
    private static File withOriginalName(MessageObject msg, File file) {
        String name = FileLoader.getDocumentFileName(msg.getDocument());
        if (TextUtils.isEmpty(name) || name.equals(file.getName())) {
            return file;
        }
        name = name.replace('/', '_').replace('\\', '_');
        try {
            File dir = new File(FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE), "kumo_forward/" + msg.getDialogId() + "_" + msg.getId());
            if (!dir.exists() && !dir.mkdirs()) {
                return file;
            }
            File target = new File(dir, name);
            if (!target.exists() || target.length() != file.length()) {
                try (FileInputStream in = new FileInputStream(file)) {
                    FileLoader.copyFile(in, target);
                }
            }
            return target;
        } catch (Exception e) {
            FileLog.e(e);
            return file;
        }
    }
}

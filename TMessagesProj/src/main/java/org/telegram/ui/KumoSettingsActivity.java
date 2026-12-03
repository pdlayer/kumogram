package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.KumoConfig;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.ArrayList;

public class KumoSettingsActivity extends UniversalFragment {
    private static final int ID_GHOST_MODE = 1;
    private static final int ID_GHOST_READ_MESSAGES = 2;
    private static final int ID_GHOST_READ_STORIES = 3;
    private static final int ID_GHOST_TYPING = 4;
    private static final int ID_GHOST_ONLINE = 5;
    private static final int ID_HIDE_SPONSORED = 6;
    private static final int ID_ALLOW_PROTECTED = 7;
    private static final int ID_LOCAL_PREMIUM = 8;
    private static final int ID_SAVE_DELETED = 9;
    private static final int ID_DISABLE_DOUBLE_TAP = 10;
    private static final int ID_TIME_SECONDS = 11;
    private static final int ID_CALCULATOR = 12;
    private static final int ID_NO_ROUNDING = 13;
    private static final int ID_SHOW_ID_DC = 14;
    private static final int ID_HIDE_PHONE = 15;
    private static final int ID_SPEED_BOOST = 16;

    public static String getEntryTitle() {
        return LocaleController.getString(R.string.KumoSettingsEntry);
    }

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        View view = super.createView(context);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        return view;
    }

    @Override
    protected RecyclerListView getListViewForSimpleGlass() {
        return listView;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    protected CharSequence getTitle() {
        return getEntryTitle();
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(HeaderFactory.of("KumoGram", BuildVars.BUILD_VERSION_STRING, this::onLogoLongPress));

        items.add(UItem.asHeader(LocaleController.getString(R.string.KumoChatsSection)));
        items.add(UItem.asCheck(ID_DISABLE_DOUBLE_TAP, LocaleController.getString(R.string.KumoDisableDoubleTap)).setChecked(KumoConfig.isDisableDoubleTap()));
        items.add(UItem.asCheck(ID_TIME_SECONDS, LocaleController.getString(R.string.KumoTimeWithSeconds)).setChecked(KumoConfig.isTimeWithSeconds()));
        items.add(UItem.asCheck(ID_CALCULATOR, LocaleController.getString(R.string.KumoCalculator)).setChecked(KumoConfig.isCalculator()));
        items.add(UItem.asCheck(ID_NO_ROUNDING, LocaleController.getString(R.string.KumoNoRounding)).setChecked(KumoConfig.isNoRounding()));
        items.add(UItem.asShadow(LocaleController.getString(R.string.KumoCalculatorInfo)));

        items.add(UItem.asHeader(LocaleController.getString(R.string.KumoProfileSection)));
        items.add(UItem.asCheck(ID_SHOW_ID_DC, LocaleController.getString(R.string.KumoShowIdDc)).setChecked(KumoConfig.isShowIdDc()));
        items.add(UItem.asCheck(ID_HIDE_PHONE, LocaleController.getString(R.string.KumoHidePhone)).setChecked(KumoConfig.isHidePhone()));
        items.add(UItem.asShadow(LocaleController.getString(R.string.KumoShowIdDcInfo)));

        items.add(UItem.asHeader(LocaleController.getString(R.string.KumoNetworkSection)));
        items.add(UItem.asCheck(ID_SPEED_BOOST, LocaleController.getString(R.string.KumoSpeedBoost)).setChecked(KumoConfig.isSpeedBoost()));
        items.add(UItem.asShadow(LocaleController.getString(R.string.KumoSpeedBoostInfo)));

        if (!KumoConfig.isSecretUnlocked()) {
            return;
        }

        items.add(UItem.asHeader(LocaleController.getString(R.string.KumoGhostModeSection)));
        boolean ghostEnabled = KumoConfig.isGhostModeEnabled();
        items.add(UItem.asCheck(ID_GHOST_MODE, LocaleController.getString(R.string.KumoGhostModeEnable)).setChecked(ghostEnabled));
        if (ghostEnabled) {
            items.add(SubCheckFactory.of(ID_GHOST_READ_MESSAGES, LocaleController.getString(R.string.KumoGhostDontReadMessages), KumoConfig.isGhostDontReadMessages()));
            items.add(SubCheckFactory.of(ID_GHOST_READ_STORIES, LocaleController.getString(R.string.KumoGhostDontReadStories), KumoConfig.isGhostDontReadStories()));
            items.add(SubCheckFactory.of(ID_GHOST_TYPING, LocaleController.getString(R.string.KumoGhostDontSendTyping), KumoConfig.isGhostDontSendTyping()));
            items.add(SubCheckFactory.of(ID_GHOST_ONLINE, LocaleController.getString(R.string.KumoGhostDontSendOnline), KumoConfig.isGhostDontSendOnline()));
        }
        items.add(UItem.asShadow(LocaleController.getString(R.string.KumoGhostModeInfo)));

        items.add(UItem.asHeader(LocaleController.getString(R.string.KumoRestrictionsSection)));
        items.add(UItem.asCheck(ID_HIDE_SPONSORED, LocaleController.getString(R.string.KumoHideSponsored)).setChecked(KumoConfig.isHideSponsored()));
        items.add(UItem.asCheck(ID_ALLOW_PROTECTED, LocaleController.getString(R.string.KumoAllowProtectedContent)).setChecked(KumoConfig.isAllowProtectedContent()));
        items.add(UItem.asCheck(ID_SAVE_DELETED, LocaleController.getString(R.string.KumoSaveDeleted)).setChecked(KumoConfig.isSaveDeleted()));
        items.add(UItem.asCheck(ID_LOCAL_PREMIUM, LocaleController.getString(R.string.KumoLocalPremium)).setChecked(KumoConfig.isLocalPremium()));
        items.add(UItem.asShadow(LocaleController.getString(R.string.KumoRestrictionsInfo)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_GHOST_MODE) {
            boolean enabled = !KumoConfig.isGhostModeEnabled();
            KumoConfig.setGhostModeEnabled(enabled);
            if (enabled && KumoConfig.isGhostDontSendOnline()) {
                sendOfflineStatus();
            }
            listView.adapter.update(true);
        } else if (item.id == ID_GHOST_READ_MESSAGES) {
            KumoConfig.setGhostDontReadMessages(!KumoConfig.isGhostDontReadMessages());
            listView.adapter.update(true);
        } else if (item.id == ID_GHOST_READ_STORIES) {
            KumoConfig.setGhostDontReadStories(!KumoConfig.isGhostDontReadStories());
            listView.adapter.update(true);
        } else if (item.id == ID_GHOST_TYPING) {
            KumoConfig.setGhostDontSendTyping(!KumoConfig.isGhostDontSendTyping());
            listView.adapter.update(true);
        } else if (item.id == ID_GHOST_ONLINE) {
            boolean enabled = !KumoConfig.isGhostDontSendOnline();
            KumoConfig.setGhostDontSendOnline(enabled);
            if (enabled && KumoConfig.isGhostModeEnabled()) {
                sendOfflineStatus();
            }
            listView.adapter.update(true);
        } else if (item.id == ID_HIDE_SPONSORED) {
            KumoConfig.setHideSponsored(!KumoConfig.isHideSponsored());
            listView.adapter.update(true);
        } else if (item.id == ID_ALLOW_PROTECTED) {
            KumoConfig.setAllowProtectedContent(!KumoConfig.isAllowProtectedContent());
            listView.adapter.update(true);
        } else if (item.id == ID_SAVE_DELETED) {
            KumoConfig.setSaveDeleted(!KumoConfig.isSaveDeleted());
            listView.adapter.update(true);
        } else if (item.id == ID_DISABLE_DOUBLE_TAP) {
            KumoConfig.setDisableDoubleTap(!KumoConfig.isDisableDoubleTap());
            listView.adapter.update(true);
        } else if (item.id == ID_TIME_SECONDS) {
            KumoConfig.setTimeWithSeconds(!KumoConfig.isTimeWithSeconds());
            LocaleController.getInstance().recreateFormatters();
            listView.adapter.update(true);
        } else if (item.id == ID_CALCULATOR || item.id == ID_NO_ROUNDING || item.id == ID_SHOW_ID_DC || item.id == ID_HIDE_PHONE || item.id == ID_SPEED_BOOST) {
            String flag = item.id == ID_CALCULATOR ? KumoConfig.FLAG_CALCULATOR
                : item.id == ID_NO_ROUNDING ? KumoConfig.FLAG_NO_ROUNDING
                : item.id == ID_SHOW_ID_DC ? KumoConfig.FLAG_SHOW_ID_DC
                : item.id == ID_HIDE_PHONE ? KumoConfig.FLAG_HIDE_PHONE
                : KumoConfig.FLAG_SPEED_BOOST;
            KumoConfig.setFlag(flag, !KumoConfig.getFlag(flag));
            if (item.id == ID_HIDE_PHONE) {
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_NAME);
            }
            listView.adapter.update(true);
        } else if (item.id == ID_LOCAL_PREMIUM) {
            KumoConfig.setLocalPremium(!KumoConfig.isLocalPremium());
            for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
                if (UserConfig.getInstance(a).isClientActivated()) {
                    NotificationCenter.getInstance(a).postNotificationName(NotificationCenter.currentUserPremiumStatusChanged);
                }
            }
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.premiumStatusChangedGlobal);
            listView.adapter.update(true);
        }
    }

    /** Long-press on the logo shows or hides the secret section. */
    private boolean onLogoLongPress(View logo) {
        KumoConfig.setSecretUnlocked(!KumoConfig.isSecretUnlocked());
        logo.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
        listView.adapter.update(true);
        return true;
    }

    private void sendOfflineStatus() {
        TL_account.updateStatus req = new TL_account.updateStatus();
        req.offline = true;
        getConnectionsManager().sendRequest(req, null);
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }

    private static class HeaderView extends LinearLayout implements Theme.Colorable {
        private final ImageView logoView;
        private final TextView nameView;
        private final TextView versionView;
        private final Theme.ResourcesProvider resourcesProvider;
        private View.OnLongClickListener logoLongPressListener;

        public HeaderView(Context context, Theme.ResourcesProvider resourcesProvider) {
            super(context);
            this.resourcesProvider = resourcesProvider;
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER_HORIZONTAL);
            setPadding(dp(16), dp(24), dp(16), dp(24));
            setLayoutParams(new RecyclerListView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ));

            logoView = new ImageView(context);
            logoView.setImageResource(R.drawable.kumo_logo);
            logoView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            logoView.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            logoView.setOnLongClickListener(v -> logoLongPressListener != null && logoLongPressListener.onLongClick(v));
            addView(logoView, LayoutHelper.createLinear(72, 72, Gravity.CENTER_HORIZONTAL));

            nameView = new TextView(context);
            nameView.setTypeface(AndroidUtilities.bold());
            nameView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 22);
            nameView.setGravity(Gravity.CENTER_HORIZONTAL);
            ThemeBind.textColor(nameView, Theme.key_windowBackgroundWhiteBlackText, resourcesProvider);
            addView(nameView, LayoutHelper.createLinear(
                LayoutHelper.WRAP_CONTENT,
                LayoutHelper.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL,
                0, 12, 0, 0
            ));

            versionView = new TextView(context);
            versionView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            versionView.setGravity(Gravity.CENTER_HORIZONTAL);
            ThemeBind.textColor(versionView, Theme.key_windowBackgroundWhiteGrayText, resourcesProvider);
            addView(versionView, LayoutHelper.createLinear(
                LayoutHelper.WRAP_CONTENT,
                LayoutHelper.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL,
                0, 4, 0, 0
            ));

            updateColors();
        }

        public void set(CharSequence name, CharSequence version, View.OnLongClickListener logoLongPressListener) {
            nameView.setText(name);
            versionView.setText(version);
            this.logoLongPressListener = logoLongPressListener;
        }

        @Override
        public void updateColors() {
            logoView.setColorFilter(new PorterDuffColorFilter(
                Theme.getColor(Theme.key_windowBackgroundWhiteBlueText, resourcesProvider),
                PorterDuff.Mode.SRC_IN
            ));
        }
    }

    public static class HeaderFactory extends UItem.UItemFactory<HeaderView> {
        static { setup(new HeaderFactory()); }

        @Override
        public HeaderView createView(Context context, RecyclerListView listView, int currentAccount, int classGuid, Theme.ResourcesProvider resourcesProvider) {
            return new HeaderView(context, resourcesProvider);
        }

        @Override
        public void bindView(View view, UItem item, boolean divider, UniversalAdapter adapter, UniversalRecyclerView listView) {
            ((HeaderView) view).set(item.text, item.subtext, item.object instanceof View.OnLongClickListener ? (View.OnLongClickListener) item.object : null);
        }

        @Override
        public boolean isShadow() {
            return true;
        }

        @Override
        public boolean isClickable() {
            return false;
        }

        public static UItem of(CharSequence name, CharSequence version, View.OnLongClickListener logoLongPressListener) {
            UItem item = UItem.ofFactory(HeaderFactory.class);
            item.text = name;
            item.subtext = version;
            item.object = logoLongPressListener;
            return item;
        }
    }

    private static class SubCheckCell extends TextCheckCell implements Theme.Colorable {
        private final Theme.ResourcesProvider resourcesProvider;
        private boolean isLast;

        public SubCheckCell(Context context, Theme.ResourcesProvider resourcesProvider) {
            super(context, 21, false, resourcesProvider);
            this.resourcesProvider = resourcesProvider;
            updateColors();
        }

        public void setIsLast(boolean last) {
            if (isLast != last) {
                isLast = last;
                updateColors();
            }
        }

        @Override
        public void updateColors() {
            int surface = Theme.getColor(Theme.key_windowBackgroundWhite, resourcesProvider);
            boolean isDark = AndroidUtilities.computePerceivedBrightness(surface) < 0.5f;
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(ColorUtils.setAlphaComponent(0xFF000000, isDark ? 48 : 16));
            float r = isLast ? dp(16) : 0f;
            bg.setCornerRadii(new float[]{0f, 0f, 0f, 0f, r, r, r, r});
            setBackground(bg);
        }
    }

    public static class SubCheckFactory extends UItem.UItemFactory<SubCheckCell> {
        static { setup(new SubCheckFactory()); }

        @Override
        public SubCheckCell createView(Context context, RecyclerListView listView, int currentAccount, int classGuid, Theme.ResourcesProvider resourcesProvider) {
            return new SubCheckCell(context, resourcesProvider);
        }

        @Override
        public void bindView(View view, UItem item, boolean divider, UniversalAdapter adapter, UniversalRecyclerView listView) {
            SubCheckCell cell = (SubCheckCell) view;
            cell.setTextAndCheck(item.text, item.checked, divider);
            cell.setIsLast(!divider);
            cell.updateColors();
        }

        public static UItem of(int id, CharSequence text, boolean checked) {
            UItem item = UItem.ofFactory(SubCheckFactory.class);
            item.id = id;
            item.text = text;
            item.checked = checked;
            return item;
        }
    }
}

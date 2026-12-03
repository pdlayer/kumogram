package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.SystemClock;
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
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.KumoConfig;
import org.telegram.messenger.LocaleController;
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
    private static final int ID_SECRET_HIDE = 6;

    // Secret ritual tuning.
    private static final float SPIN_MIN_SPEED = 1.0f; // rad/s around the vertical axis
    private static final long SPIN_IDLE_RESET_MS = 1500;
    private static final float FULL_TURN = (float) (Math.PI * 2);
    private static final int JUMPS_REQUIRED = 20;
    private static final float JUMP_AIR_G = 0.6f;     // in the air: close to free fall
    private static final float JUMP_LANDING_G = 1.6f; // landing spike
    private static final long JUMP_MIN_INTERVAL_MS = 250;
    private static final long JUMP_GAP_RESET_MS = 2500;

    private SensorManager sensorManager;
    private final float[] gravity = new float[3];
    private boolean hasGravity;
    private long lastGyroTimestamp;
    private float spinAngle;
    private long lastSpinMotionAt;
    private boolean jumpArmed;
    private int jumpCount;
    private long lastJumpAt;

    private final SensorEventListener secretListener = new SensorEventListener() {
        @Override
        public void onSensorChanged(SensorEvent event) {
            int type = event.sensor.getType();
            if (type == Sensor.TYPE_ACCELEROMETER) {
                onAccelerometer(event);
            } else if (type == Sensor.TYPE_GYROSCOPE) {
                onGyroscope(event);
            }
        }

        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }
    };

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
    public void onResume() {
        super.onResume();
        startSecretSensors();
        if (listView != null) {
            listView.adapter.update(false);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        stopSecretSensors();
    }

    @Override
    public void onFragmentDestroy() {
        stopSecretSensors();
        super.onFragmentDestroy();
    }

    @Override
    protected CharSequence getTitle() {
        return getEntryTitle();
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(HeaderFactory.of("KumoGram", BuildVars.BUILD_VERSION_STRING, this::onPillowLongPress));

        if (!KumoConfig.isSecretUnlocked()) {
            items.add(UItem.asShadow(LocaleController.getString(R.string.KumoSecretHint)));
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
        items.add(UItem.asButton(ID_SECRET_HIDE, LocaleController.getString(R.string.KumoSecretHide)));
        items.add(UItem.asShadow(LocaleController.getString(R.string.KumoSecretHideInfo)));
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
        } else if (item.id == ID_SECRET_HIDE) {
            KumoConfig.lockSecret();
            startSecretSensors();
            listView.adapter.update(true);
        }
    }

    private boolean onPillowLongPress(View logo) {
        if (KumoConfig.isSecretUnlocked() || !KumoConfig.advanceSecretStep(KumoConfig.SECRET_STEP_PILLOW)) {
            return false;
        }
        stopSecretSensors();
        logo.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
        logo.animate().cancel();
        logo.animate().rotationBy(720f).setDuration(900).start();
        listView.adapter.update(true);
        return true;
    }

    private void startSecretSensors() {
        if (KumoConfig.isSecretUnlocked() || sensorManager != null) {
            return;
        }
        SensorManager manager = (SensorManager) ApplicationLoader.applicationContext.getSystemService(Context.SENSOR_SERVICE);
        if (manager == null) {
            return;
        }
        Sensor accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        Sensor gyroscope = manager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
        if (accelerometer == null) {
            return;
        }
        sensorManager = manager;
        hasGravity = false;
        lastGyroTimestamp = 0;
        spinAngle = 0;
        lastSpinMotionAt = 0;
        jumpArmed = false;
        jumpCount = 0;
        lastJumpAt = 0;
        manager.registerListener(secretListener, accelerometer, SensorManager.SENSOR_DELAY_GAME);
        if (gyroscope != null) {
            manager.registerListener(secretListener, gyroscope, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    private void stopSecretSensors() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(secretListener);
            sensorManager = null;
        }
    }

    private void onAccelerometer(SensorEvent event) {
        float x = event.values[0];
        float y = event.values[1];
        float z = event.values[2];
        if (!hasGravity) {
            gravity[0] = x;
            gravity[1] = y;
            gravity[2] = z;
            hasGravity = true;
        } else {
            final float alpha = 0.9f;
            gravity[0] = alpha * gravity[0] + (1 - alpha) * x;
            gravity[1] = alpha * gravity[1] + (1 - alpha) * y;
            gravity[2] = alpha * gravity[2] + (1 - alpha) * z;
        }

        if (KumoConfig.getSecretStep() != KumoConfig.SECRET_STEP_JUMPS) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (jumpCount > 0 && now - lastJumpAt > JUMP_GAP_RESET_MS) {
            jumpCount = 0;
        }
        float g = (float) Math.sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH;
        if (g < JUMP_AIR_G) {
            jumpArmed = true;
        } else if (jumpArmed && g > JUMP_LANDING_G && now - lastJumpAt > JUMP_MIN_INTERVAL_MS) {
            jumpArmed = false;
            jumpCount++;
            lastJumpAt = now;
            if (jumpCount >= JUMPS_REQUIRED) {
                jumpCount = 0;
                onSecretStepDone(KumoConfig.SECRET_STEP_JUMPS);
            }
        }
    }

    private void onGyroscope(SensorEvent event) {
        long previous = lastGyroTimestamp;
        lastGyroTimestamp = event.timestamp;
        if (KumoConfig.getSecretStep() != KumoConfig.SECRET_STEP_SPIN || !hasGravity || previous == 0) {
            return;
        }
        float dt = (event.timestamp - previous) * 1e-9f;
        if (dt <= 0f || dt > 0.2f) {
            return;
        }
        float gNorm = (float) Math.sqrt(gravity[0] * gravity[0] + gravity[1] * gravity[1] + gravity[2] * gravity[2]);
        if (gNorm < 1f) {
            return;
        }
        // Angular speed around the world vertical axis, whatever way the phone is held.
        float vertical = (event.values[0] * gravity[0] + event.values[1] * gravity[1] + event.values[2] * gravity[2]) / gNorm;
        long now = SystemClock.elapsedRealtime();
        if (Math.abs(vertical) >= SPIN_MIN_SPEED) {
            lastSpinMotionAt = now;
        } else if (now - lastSpinMotionAt > SPIN_IDLE_RESET_MS) {
            spinAngle = 0;
        }
        spinAngle += vertical * dt;
        if (Math.abs(spinAngle) >= FULL_TURN) {
            spinAngle = 0;
            onSecretStepDone(KumoConfig.SECRET_STEP_SPIN);
        }
    }

    private void onSecretStepDone(int step) {
        AndroidUtilities.runOnUIThread(() -> {
            if (!KumoConfig.advanceSecretStep(step)) {
                return;
            }
            View target = findHeaderLogo();
            if (target == null) {
                target = fragmentView;
            }
            if (target != null) {
                target.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING);
            }
            View logo = findHeaderLogo();
            if (logo != null) {
                logo.animate().cancel();
                logo.animate().rotationBy(360f).setDuration(600).start();
            }
        });
    }

    private View findHeaderLogo() {
        if (listView == null) {
            return null;
        }
        for (int i = 0; i < listView.getChildCount(); i++) {
            View child = listView.getChildAt(i);
            if (child instanceof HeaderView) {
                return ((HeaderView) child).logoView;
            }
        }
        return null;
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
        private View.OnLongClickListener pillowListener;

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
            logoView.setImageResource(R.drawable.kumo_settings_icon);
            logoView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            logoView.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            logoView.setOnLongClickListener(v -> pillowListener != null && pillowListener.onLongClick(v));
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

        public void set(CharSequence name, CharSequence version, View.OnLongClickListener pillowListener) {
            nameView.setText(name);
            versionView.setText(version);
            this.pillowListener = pillowListener;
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

        public static UItem of(CharSequence name, CharSequence version, View.OnLongClickListener pillowListener) {
            UItem item = UItem.ofFactory(HeaderFactory.class);
            item.text = name;
            item.subtext = version;
            item.object = pillowListener;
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

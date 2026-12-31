package com.android.server.frontlight;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.onyx.hardware.IFrontlight;
import android.os.Binder;
import android.os.SystemProperties;
import android.util.Slog;
import android.view.Display;

import com.android.server.SystemService;

public final class FrontlightService extends SystemService {
    private static final String TAG = "FrontlightService";
    private static final String SERVICE = "frontlight";
    private static final String WARMTH_PROP = "persist.vendor.go7fl.ct";

    private boolean mWarned;

    public FrontlightService(Context context) {
        super(context);
    }

    @Override
    public void onStart() {
        publishBinderService(SERVICE, new IFrontlight.Stub() {
            @Override
            public int getBrightness() {
                return readBrightness();
            }

            @Override
            public void setBrightness(int level) {
                writeBrightness(level);
            }

            @Override
            public int getWarmth() {
                int level = SystemProperties.getInt(WARMTH_PROP, 0);
                return Math.max(0, Math.min(FrontlightLevels.MAX_LEVEL, level));
            }

            @Override
            public void setWarmth(int level) {
                writeWarmth(level);
            }
        });
    }

    private int readBrightness() {
        final long token = Binder.clearCallingIdentity();
        try {
            return FrontlightLevels.toLevel(displayManager().getBrightness(Display.DEFAULT_DISPLAY));
        } catch (RuntimeException e) {
            warn("cannot read the brightness", e);
            return 0;
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private void writeBrightness(int level) {
        if (level < 0 || level > FrontlightLevels.MAX_LEVEL) {
            return;
        }
        final long token = Binder.clearCallingIdentity();
        try {
            displayManager().setBrightness(Display.DEFAULT_DISPLAY,
                    FrontlightLevels.toBrightness(level));
        } catch (RuntimeException e) {
            warn("cannot set the brightness", e);
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    private void writeWarmth(int level) {
        if (level < 0 || level > FrontlightLevels.MAX_LEVEL) {
            return;
        }
        try {
            SystemProperties.set(WARMTH_PROP, Integer.toString(level));
        } catch (RuntimeException e) {
            warn("cannot set " + WARMTH_PROP, e);
        }
    }

    private DisplayManager displayManager() {
        return getContext().getSystemService(DisplayManager.class);
    }

    private synchronized void warn(String what, RuntimeException e) {
        if (!mWarned) {
            mWarned = true;
            Slog.w(TAG, what, e);
        }
    }
}

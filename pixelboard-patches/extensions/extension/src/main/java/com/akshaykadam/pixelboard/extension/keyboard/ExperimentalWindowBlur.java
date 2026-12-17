package com.akshaykadam.pixelboard.extension.keyboard;

import android.content.Context;
import android.content.ContextWrapper;
import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.util.TypedValue;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

/** Best effort compositor request, limited to an actual translucent IME window. */
final class ExperimentalWindowBlur {
    private Window ownedWindow;
    private int originalRadius;
    private boolean enabled;

    boolean update(View base, boolean requested) {
        if (!requested || Build.VERSION.SDK_INT < 31 || !base.isAttachedToWindow()) {
            release();
            return false;
        }
        return Api31.update(this, base);
    }

    void release() {
        if (ownedWindow != null && Build.VERSION.SDK_INT >= 31) {
            Api31.restore(ownedWindow, originalRadius);
        }
        ownedWindow = null;
        enabled = false;
    }

    private static Window findImeWindow(Context context) {
        for (int i = 0; context != null && i < 12; i++) {
            if (context instanceof InputMethodService) {
                android.app.Dialog dialog = ((InputMethodService) context).getWindow();
                return dialog == null ? null : dialog.getWindow();
            }
            if (!(context instanceof ContextWrapper)) break;
            Context next = ((ContextWrapper) context).getBaseContext();
            if (next == context) break;
            context = next;
        }
        return null;
    }

    private static final class Api31 {
        static boolean update(ExperimentalWindowBlur state, View base) {
            try {
                Window candidate = findImeWindow(base.getContext());
                if (candidate == null
                        || candidate.getAttributes().type != WindowManager.LayoutParams.TYPE_INPUT_METHOD
                        || (candidate.getAttributes().flags & WindowManager.LayoutParams.FLAG_SECURE) != 0
                        || candidate.getDecorView().getWindowToken() != base.getWindowToken()) {
                    state.release();
                    return false;
                }
                TypedValue translucent = new TypedValue();
                TypedValue floating = new TypedValue();
                Context context = candidate.getContext();
                WindowManager manager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
                if (!context.getTheme().resolveAttribute(android.R.attr.windowIsTranslucent,
                        translucent, true) || translucent.data == 0
                        || !context.getTheme().resolveAttribute(android.R.attr.windowIsFloating,
                                floating, true) || floating.data == 0 || manager == null
                        || !manager.isCrossWindowBlurEnabled()) {
                    state.release();
                    return false;
                }
                if (state.ownedWindow != candidate) {
                    state.release();
                    TypedValue radius = new TypedValue();
                    state.originalRadius = context.getTheme().resolveAttribute(
                            android.R.attr.windowBackgroundBlurRadius, radius, true)
                            && radius.type == TypedValue.TYPE_DIMENSION
                            ? TypedValue.complexToDimensionPixelSize(radius.data,
                                    context.getResources().getDisplayMetrics()) : 0;
                    candidate.setBackgroundBlurRadius(Math.round(
                            24 * base.getResources().getDisplayMetrics().density));
                    state.ownedWindow = candidate;
                    state.enabled = true;
                }
                return state.enabled;
            } catch (RuntimeException | LinkageError ignored) {
                state.release();
                return false;
            }
        }

        static void restore(Window window, int radius) {
            try { window.setBackgroundBlurRadius(radius); }
            catch (RuntimeException | LinkageError ignored) { /* window may be disposed */ }
        }
    }
}

package com.rodrigosalesf.auroralab;

import android.content.Context;
import android.os.Build;
import android.util.TypedValue;
import android.view.Window;
import android.view.WindowManager;

final class WindowBlur {
    private Window owned;
    private final Context context;
    WindowBlur(Context context) { this.context=context; }

    boolean apply(Window w, boolean requested) {
        if (Build.VERSION.SDK_INT<31 || !requested || w==null) { release(); return false; }
        return Api31.apply(this,w);
    }

    void release() {
        if (owned!=null && Build.VERSION.SDK_INT>=31) Api31.clear(owned);
        owned=null;
    }

    private static boolean flag(Context context,int attr) {
        TypedValue value=new TypedValue();
        return context.getTheme().resolveAttribute(attr,value,true) && value.data!=0;
    }
    private static final class Api31 {
        static boolean apply(WindowBlur self, Window w) {
            try {
                WindowManager wm=(WindowManager)w.getContext().getSystemService(Context.WINDOW_SERVICE);
                if (wm==null || !wm.isCrossWindowBlurEnabled() ||
                    !flag(w.getContext(),android.R.attr.windowIsTranslucent) ||
                    !flag(w.getContext(),android.R.attr.windowIsFloating) ||
                    (w.getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE)!=0) {
                    self.release(); return false;
                }
                if(self.owned!=w) {
                    self.release();
                    w.setBackgroundBlurRadius(Math.round(28*self.context.getResources().getDisplayMetrics().density));
                    self.owned=w;
                }
                return true; // API request accepted; not proof of visible compositor output.
            } catch(RuntimeException | LinkageError e) { self.release(); return false; }
        }
        static void clear(Window w) {
            try { w.setBackgroundBlurRadius(0); } catch(RuntimeException | LinkageError ignored) {}
        }
    }
}

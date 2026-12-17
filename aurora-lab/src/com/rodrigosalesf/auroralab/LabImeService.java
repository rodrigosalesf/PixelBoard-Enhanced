package com.rodrigosalesf.auroralab;

import android.inputmethodservice.InputMethodService;
import android.view.View;
import android.view.Window;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;

public final class LabImeService extends InputMethodService {
    private LabKeyboard keyboard;
    private WindowBlur blur;
    private ImeSafeArea safeArea;

    @Override public void onCreate(){
        super.onCreate();
        blur=new WindowBlur(this);
    }
    private Window imeWindow(){return getWindow()==null?null:getWindow().getWindow();}
    @Override public View onCreateInputView(){
        keyboard=new LabKeyboard(this,new LabKeyboard.Actions(){
            public void type(String s){InputConnection i=getCurrentInputConnection();if(i!=null)i.commitText(s,1);}
            public void erase(){InputConnection i=getCurrentInputConnection();if(i!=null)i.deleteSurroundingTextInCodePoints(1,0);}
            public void enter(){if(!sendDefaultEditorAction(true)){InputConnection i=getCurrentInputConnection();if(i!=null)i.commitText("\n",1);}}
            public void switchKeyboard(){InputMethodManager m=(InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE);if(m!=null)m.showInputMethodPicker();}
            public void modeChanged(MaterialMode m){m.save(LabImeService.this);apply(m);}
        });
        keyboard.view.setImeSurface(true);
        safeArea=new ImeSafeArea(keyboard.view);
        styleNavigation();
        apply(MaterialMode.load(this));
        return keyboard.view;
    }
    private void apply(MaterialMode m){
        boolean nativeBlur=blur.apply(imeWindow(),m==MaterialMode.FROST);
        if(keyboard!=null)keyboard.updateMaterial(m,nativeBlur);
    }
    private void styleNavigation(){
        Window w=imeWindow();
        if(w==null)return;
        // Appearance only; the system navigation controls remain enabled.
        w.setNavigationBarColor(0xff1c102e);
        w.setNavigationBarContrastEnforced(false);
        if(android.os.Build.VERSION.SDK_INT>=30){
            android.view.WindowInsetsController controller=w.getInsetsController();
            if(controller!=null)controller.setSystemBarsAppearance(0,
                    android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
        }else{
            View decor=w.getDecorView();
            decor.setSystemUiVisibility(decor.getSystemUiVisibility()&~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }
    }
    @Override public void onWindowShown(){
        super.onWindowShown();
        styleNavigation();
        apply(MaterialMode.load(this));
        if(safeArea!=null)safeArea.refresh();
    }
    @Override public void onWindowHidden(){if(blur!=null)blur.release();super.onWindowHidden();}
    @Override public void onDestroy(){if(blur!=null)blur.release();keyboard=null;safeArea=null;super.onDestroy();}
    @Override public boolean onEvaluateFullscreenMode(){return false;}
}

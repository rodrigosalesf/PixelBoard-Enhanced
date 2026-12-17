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

    @Override public void onCreate(){
        super.onCreate();
        blur=new WindowBlur(this);
    }
    private Window imeWindow(){return getWindow()==null?null:getWindow().getWindow();}
    @Override public View onCreateInputView(){
        keyboard=new LabKeyboard(this,new LabKeyboard.Actions(){
            public void type(String s){InputConnection i=getCurrentInputConnection();if(i!=null)i.commitText(s,1);}
            public void erase(){InputConnection i=getCurrentInputConnection();if(i!=null)i.deleteSurroundingTextInCodePoints(1,0);}
            public void enter(){InputConnection i=getCurrentInputConnection();if(i!=null)i.commitText("\n",1);}
            public void switchKeyboard(){InputMethodManager m=(InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE);if(m!=null)m.showInputMethodPicker();}
            public void modeChanged(MaterialMode m){m.save(LabImeService.this);apply(m);}
        });
        apply(MaterialMode.load(this));
        return keyboard.view;
    }
    private void apply(MaterialMode m){
        boolean nativeBlur=blur.apply(imeWindow(),m==MaterialMode.FROST);
        if(keyboard!=null)keyboard.updateMaterial(m,nativeBlur);
    }
    @Override public void onWindowShown(){super.onWindowShown();apply(MaterialMode.load(this));}
    @Override public void onWindowHidden(){if(blur!=null)blur.release();super.onWindowHidden();}
    @Override public void onDestroy(){if(blur!=null)blur.release();keyboard=null;super.onDestroy();}
    @Override public boolean onEvaluateFullscreenMode(){return false;}
}

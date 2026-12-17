package com.rodrigosalesf.auroralab;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

final class LabKeyboard {
    interface Actions {
        void type(String s);
        void erase();
        void enter();
        void switchKeyboard();
        void modeChanged(MaterialMode m);
    }
    final GlassSurface view;
    private final Context ctx;
    private final Actions actions;
    private final LinearLayout rows;
    private final TextView status;
    private final Button selector;
    private MaterialMode mode;
    private boolean upper, symbols;
    LabKeyboard(Context c, Actions a) {
        ctx=c; actions=a;
        mode=MaterialMode.load(c);
        view=new GlassSurface(c);
        view.setPadding(dp(8),dp(9),dp(8),dp(8));
        LinearLayout header=new LinearLayout(c);header.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand=new TextView(c);brand.setText("AURORA");brand.setTextColor(0xffeee5ff);
        brand.setTextSize(15);brand.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        header.addView(brand,new LinearLayout.LayoutParams(0,dp(42),1));
        selector=button(mode.title,0xff513876);
        selector.setTextSize(12);selector.setOnClickListener(v->actions.modeChanged(mode.next()));
        header.addView(selector,new LinearLayout.LayoutParams(dp(158),dp(42)));
        view.addView(header,new LinearLayout.LayoutParams(-1,dp(42)));
        status=new TextView(c);status.setTextColor(0xffd6c8ef);status.setTextSize(11);
        status.setMinHeight(dp(20));view.addView(status,new LinearLayout.LayoutParams(-1,-2));
        rows=new LinearLayout(c);rows.setOrientation(LinearLayout.VERTICAL);
        view.addView(rows,new LinearLayout.LayoutParams(-1,-2));
        renderKeys();
        updateMaterial(mode,false);
        view.post(this::refreshStatus);
    }
    void updateMaterial(MaterialMode m, boolean nativeBlur) {
        mode=m;view.setMaterial(m,nativeBlur);selector.setText(m.title);refreshStatus();
        view.post(this::refreshStatus);
    }
    private void refreshStatus(){status.setText(view.activeDescription());}
    private int dp(float n){return Math.round(n*ctx.getResources().getDisplayMetrics().density);}
    private Button button(String label,int color) {
        Button b=new Button(ctx);
        b.setAllCaps(false);b.setText(label);b.setTextSize(17);b.setTextColor(Color.WHITE);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);
        b.setPadding(0,0,0,0);b.setGravity(Gravity.CENTER);
        b.setStateListAnimator(null);
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{color,(color&0xffffff)|0xc4000000});
        g.setCornerRadius(dp(12));g.setStroke(dp(1),0x59D6BFFF);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55E2D5FF),g,null));
        return b;
    }
    private LinearLayout row(){
        LinearLayout r=new LinearLayout(ctx);r.setGravity(Gravity.CENTER);
        rows.addView(r,new LinearLayout.LayoutParams(-1,dp(49)));return r;
    }
    private void key(LinearLayout row,String label,String accessibility,float weight,Runnable cb,boolean meta) {
        Button b=button(label,meta?0xff513776:0xff35254e);
        b.setContentDescription(accessibility);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(43),weight);
        p.setMargins(dp(2),dp(3),dp(2),dp(3));row.addView(b,p);
        b.setOnClickListener(v->cb.run());
    }
    private void characters(LinearLayout row,String letters){
        for(int i=0;i<letters.length();i++){
            String s=String.valueOf(letters.charAt(i));
            if(upper&&!symbols)s=s.toUpperCase(java.util.Locale.ROOT);
            final String value=s;
            key(row,value,value,1f,()->{actions.type(value);if(upper&&!symbols){upper=false;renderKeys();}},false);
        }
    }
    private void renderKeys(){
        rows.removeAllViews();
        characters(row(),symbols?"1234567890":"qwertyuiop");
        characters(row(),symbols?"@#$%&*-+=":"asdfghjkl");
        LinearLayout third=row();
        key(third,upper?"⬆":"⇧","Maiúsculas",1.25f,()->{upper=!upper;renderKeys();},true);
        characters(third,symbols?"!?.,:;/":"zxcvbnm");
        key(third,"⌫","Apagar",1.25f,actions::erase,true);
        LinearLayout last=row();
        key(last,symbols?"ABC":"123","Letras ou números",1.35f,()->{symbols=!symbols;renderKeys();},true);
        key(last,"🌐","Trocar teclado",1.0f,actions::switchKeyboard,true);
        key(last,",","Vírgula",.8f,()->actions.type(","),false);
        key(last,"espaço","Espaço",4.4f,()->actions.type(" "),false);
        key(last,".","Ponto",.8f,()->actions.type("."),false);
        key(last,"↵","Enter",1.3f,actions::enter,true);
    }
}

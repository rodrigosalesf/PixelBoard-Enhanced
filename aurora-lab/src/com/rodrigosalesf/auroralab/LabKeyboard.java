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
        view.setPadding(dp(7),dp(6),dp(7),dp(5));
        LinearLayout header=new LinearLayout(c);header.setGravity(Gravity.CENTER_VERTICAL);
        status=new TextView(c);status.setTextColor(0xffd6c8ef);status.setTextSize(11);
        status.setGravity(Gravity.CENTER_VERTICAL);status.setSingleLine(true);
        status.setEllipsize(android.text.TextUtils.TruncateAt.END);
        header.addView(status,new LinearLayout.LayoutParams(0,dp(36),1));
        selector=button(mode.title,0xff513876);
        selector.setTextSize(12);selector.setOnClickListener(v->actions.modeChanged(mode.next()));
        header.addView(selector,new LinearLayout.LayoutParams(dp(128),dp(36)));
        view.addView(header,new LinearLayout.LayoutParams(-1,dp(38)));
        rows=new LinearLayout(c);rows.setOrientation(LinearLayout.VERTICAL);
        view.addView(rows,new LinearLayout.LayoutParams(-1,-2));
        renderKeys();
        updateMaterial(mode,false);
        view.post(this::refreshStatus);
    }
    void updateMaterial(MaterialMode m, boolean nativeBlur) {
        boolean changed=mode!=m;
        mode=m;view.setMaterial(m,nativeBlur);selector.setText(m.title);refreshStatus();
        if(changed)renderKeys();
        view.post(this::refreshStatus);
    }
    private void refreshStatus(){
        String description=view.activeDescription();
        status.setText(description);
        selector.setContentDescription(mode.title+" · "+description+" · trocar material");
    }
    private int dp(float n){return Math.round(n*ctx.getResources().getDisplayMetrics().density);}
    private Button button(String label,int color) {
        Button b=new Button(ctx);
        b.setAllCaps(false);b.setText(label);b.setTextSize(17);b.setTextColor(0xfff9f4ff);
        b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        b.setMinWidth(0);b.setMinimumWidth(0);b.setMinHeight(0);b.setMinimumHeight(0);
        b.setPadding(0,0,0,0);b.setGravity(Gravity.CENTER);
        b.setStateListAnimator(null);
        boolean meta=color==0xff513876||color==0xff513776;
        int top=meta?0xB06F4B9B:mode==MaterialMode.LENS?0x80624792:0x78583A80;
        int bottom=meta?0x98482F72:0x641C102E;
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{top,bottom});
        g.setCornerRadius(dp(10));g.setStroke(Math.max(1,dp(.55f)),meta?0x68EBD8FF:0x35D9C4FF);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x55E2D5FF),g,null));
        return b;
    }
    private LinearLayout row(){
        LinearLayout r=new LinearLayout(ctx);r.setGravity(Gravity.CENTER);
        rows.addView(r,new LinearLayout.LayoutParams(-1,dp(47)));return r;
    }
    private void key(LinearLayout row,String label,String accessibility,float weight,Runnable cb,boolean meta) {
        Button b=button(label,meta?0xff513776:0xff35254e);
        b.setContentDescription(accessibility);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(43),weight);
        p.setMargins(dp(2),dp(2),dp(2),dp(2));row.addView(b,p);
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

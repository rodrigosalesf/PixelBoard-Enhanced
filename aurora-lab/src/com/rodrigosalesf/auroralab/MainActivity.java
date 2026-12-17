package com.rodrigosalesf.auroralab;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class MainActivity extends Activity {
    private LabKeyboard preview;
    private EditText field;
    private final Button[] modeButtons=new Button[3];
    private MaterialMode mode;
    private Dialog activeDialog;
    private WindowBlur dialogBlur;

    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        mode=MaterialMode.load(this);
        ScrollView scroller=new ScrollView(this);scroller.setFillViewport(true);
        LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18),dp(14),dp(18),dp(18));
        body.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xff25143e,0xff171227,0xff3a244b,0xff1b152c}));
        scroller.addView(body,new ScrollView.LayoutParams(-1,-2));setContentView(scroller);
        scroller.setOnApplyWindowInsetsListener((v,insets)->{
            if(android.os.Build.VERSION.SDK_INT>=30) {
                android.graphics.Insets b=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                v.setPadding(b.left,b.top,b.right,b.bottom);
            } else {
                v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
        TextView title=text("Aurora Glass Lab",28,0xfff2eaff);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        body.addView(title);
        TextView intro=text("Laboratório de materiais para Android. Nenhum dado de digitação é coletado.",14,0xffd1c3e4);
        body.addView(intro);
        addSpace(body,12);
        for(MaterialMode m:MaterialMode.values()){
            Button b=action(m.title+(m==MaterialMode.FROST?" · compositor":m==MaterialMode.LENS?" · AGSL":" · paleta dinâmica"),()->change(m));
            modeButtons[m.ordinal()]=b;body.addView(b,new LinearLayout.LayoutParams(-1,dp(46)));
        }
        addSpace(body,10);
        field=new EditText(this);field.setTextColor(Color.WHITE);field.setHintTextColor(0xffb9a6cd);
        field.setHint("Digite uma frase de teste");field.setSingleLine(false);
        field.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        field.setPadding(dp(12),dp(6),dp(12),dp(6));field.setSaveEnabled(false);
        // Preview key events change only this visible, disposable test field.
        body.addView(field,new LinearLayout.LayoutParams(-1,dp(72)));
        addSpace(body,8);
        preview=new LabKeyboard(this,new LabKeyboard.Actions(){
            public void type(String s){replaceSelection(s);}
            public void erase(){int a=Math.max(0,field.getSelectionStart()),b=Math.max(0,field.getSelectionEnd());if(a==b&&a>0)a=Character.offsetByCodePoints(field.getText(),a,-1);field.getText().delete(Math.min(a,b),Math.max(a,b));}
            public void enter(){replaceSelection("\n");}
            public void switchKeyboard(){picker();}
            public void modeChanged(MaterialMode m){change(m);}
        });
        body.addView(preview.view,new LinearLayout.LayoutParams(-1,-2));
        addSpace(body,12);
        body.addView(action("Testar desfoque em janela flutuante",this::showBlurDialog),new LinearLayout.LayoutParams(-1,dp(50)));
        body.addView(action("Ativar o teclado experimental",()->startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))),new LinearLayout.LayoutParams(-1,dp(50)));
        body.addView(action("Selecionar teclado do sistema",this::picker),new LinearLayout.LayoutParams(-1,dp(50)));
        TextView note=text("O teste flutuante usa apenas esta tela. No teclado real, o Android pode negar o desfoque; neste caso há fallback opaco. O shader refrata um padrão interno, não o conteúdo de outros apps.",13,0xffcabbdc);
        body.addView(note);
        change(mode);body.setFocusableInTouchMode(true);body.requestFocus();
    }
    private void replaceSelection(String s){
        int a=Math.max(0,field.getSelectionStart()),b=Math.max(0,field.getSelectionEnd());
        field.getText().replace(Math.min(a,b),Math.max(a,b),s);
    }
    private TextView text(String s,int size,int color){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;
    }
    private void addSpace(LinearLayout l,int height){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(height)));}
    private Button action(String label,Runnable r){
        Button b=new Button(this);b.setAllCaps(false);b.setText(label);b.setTextColor(Color.WHITE);
        b.setOnClickListener(v->r.run());return b;
    }
    private void change(MaterialMode m){
        mode=m;m.save(this);
        if(preview!=null)preview.updateMaterial(m,false);
        for(MaterialMode value:MaterialMode.values()){
            Button b=modeButtons[value.ordinal()];
            if(b!=null){b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(value==m?0xff654794:0xff39294d));b.setSelected(value==m);}
        }
    }
    @Override protected void onResume(){super.onResume();if(preview!=null)change(MaterialMode.load(this));}
    private void picker(){InputMethodManager im=(InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE);if(im!=null)im.showInputMethodPicker();}
    private void showBlurDialog(){
        if(activeDialog!=null&&activeDialog.isShowing())return;
        Dialog d=new Dialog(this,R.style.LabDialogTheme);
        activeDialog=d;
        GlassSurface panel=new GlassSurface(this);panel.setPadding(dp(18),dp(18),dp(18),dp(14));
        TextView title=text("Teste do compositor",21,Color.WHITE);
        panel.addView(title);
        TextView status=text("Verificando suporte...",14,0xffe0d5f6);panel.addView(status);
        panel.addView(action("Fechar",d::dismiss));
        d.setContentView(panel);
        WindowBlur controller=new WindowBlur(this);dialogBlur=controller;
        d.setOnDismissListener(x->{controller.release();dialogBlur=null;activeDialog=null;});
        d.show();
        Window w=d.getWindow();if(w!=null)w.setLayout((int)(getResources().getDisplayMetrics().widthPixels*.84),-2);
        boolean requested=controller.apply(w,true);
        panel.setMaterial(MaterialMode.FROST,requested);
        status.setText(requested?"Desfoque solicitado. Observe o padrão atrás da janela.":"Desfoque não disponível nesta janela; fallback ativo.");
    }
    @Override protected void onDestroy(){
        if(dialogBlur!=null)dialogBlur.release();
        if(activeDialog!=null)activeDialog.dismiss();
        super.onDestroy();
    }
}

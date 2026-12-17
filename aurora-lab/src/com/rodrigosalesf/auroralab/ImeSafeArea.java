package com.rodrigosalesf.auroralab;

import android.content.Context;
import android.graphics.Insets;
import android.graphics.Rect;
import android.os.Build;
import android.util.DisplayMetrics;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;

/** Keep reachable keys above the OS navigation controls without hiding those controls. */
final class ImeSafeArea {
    private final View panel;
    private final int baseLeft,baseTop,baseRight,baseBottom;
    private final int[] location=new int[2];
    private final Rect display=new Rect();
    private boolean pending;
    private WindowInsets delivered;

    ImeSafeArea(View view) {
        panel=view;
        baseLeft=view.getPaddingLeft();baseTop=view.getPaddingTop();
        baseRight=view.getPaddingRight();baseBottom=view.getPaddingBottom();
        panel.setOnApplyWindowInsetsListener((v,insets)->{
            delivered=insets;
            refresh();
            return insets; // do not consume IME/OS insets
        });
        panel.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->refresh());
        panel.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            @Override public void onViewAttachedToWindow(View v){v.requestApplyInsets();refresh();}
            @Override public void onViewDetachedFromWindow(View v){delivered=null;}
        });
        panel.requestApplyInsets();refresh();
    }
    void refresh(){
        if(pending)return;
        pending=true;
        panel.post(()->{pending=false;apply();});
    }
    private void apply(){
        if(!panel.isAttachedToWindow()||panel.getWidth()==0||panel.getHeight()==0)return;
        WindowManager wm=(WindowManager)panel.getContext().getSystemService(Context.WINDOW_SERVICE);
        if(wm==null)return;
        WindowInsets root=panel.getRootWindowInsets();
        int left=0,right=0,bottom=0;
        if(Build.VERSION.SDK_INT>=30){
            android.view.WindowMetrics metrics=wm.getCurrentWindowMetrics();
            display.set(metrics.getBounds());
            Insets n=metrics.getWindowInsets().getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars());
            left=n.left;right=n.right;bottom=n.bottom;
            if(root!=null){
                Insets v=root.getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars());
                left=Math.max(left,v.left);right=Math.max(right,v.right);bottom=Math.max(bottom,v.bottom);
            }
            if(delivered!=null){
                Insets v=delivered.getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars());
                left=Math.max(left,v.left);right=Math.max(right,v.right);bottom=Math.max(bottom,v.bottom);
            }
        }else{
            DisplayMetrics metrics=new DisplayMetrics();
            wm.getDefaultDisplay().getRealMetrics(metrics);
            display.set(0,0,metrics.widthPixels,metrics.heightPixels);
            if(root!=null){
                left=root.getStableInsetLeft();right=root.getStableInsetRight();bottom=root.getStableInsetBottom();
            }
            if(delivered!=null){
                left=Math.max(left,delivered.getStableInsetLeft());
                right=Math.max(right,delivered.getStableInsetRight());
                bottom=Math.max(bottom,delivered.getStableInsetBottom());
            }
        }
        panel.getLocationOnScreen(location);
        int endX=location[0]+panel.getWidth(),endY=location[1]+panel.getHeight();
        float density=panel.getResources().getDisplayMetrics().density;
        int max=Math.round(96*density);
        left=Math.min(max,left);right=Math.min(max,right);bottom=Math.min(max,bottom);
        // Some IME decor implementations consume navigation insets before dispatch.
        // When the panel touches the physical bottom and no side bar is declared,
        // reserve a conservative 48dp only for this zero-inset case.
        if(bottom==0&&left==0&&right==0&&endY>=display.bottom-2
                &&display.width()>0&&display.height()>0) bottom=Math.round(48*density);
        int safeL=baseLeft+SafeAreaMath.leftOverlap(location[0],display.left,left);
        int safeR=baseRight+SafeAreaMath.overlap(endX,display.right,right);
        int safeB=baseBottom+SafeAreaMath.overlap(endY,display.bottom,bottom);
        if(panel.getPaddingLeft()!=safeL||panel.getPaddingRight()!=safeR||panel.getPaddingBottom()!=safeB){
            panel.setPadding(safeL,baseTop,safeR,safeB);
        }
    }
}

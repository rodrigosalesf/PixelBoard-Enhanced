package com.rodrigosalesf.auroralab;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.os.Build;
import android.os.PowerManager;
import android.os.SystemClock;
import android.widget.LinearLayout;

final class GlassSurface extends LinearLayout {
    private MaterialMode mode=MaterialMode.FROST;
    private boolean nativeBlur, shaderFailed, imeSurface;
    private final Paint base=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.Path auroraClip=new android.graphics.Path();
    private Object lens;
    private final int accent;
    private int cachedWidth, cachedHeight;
    private boolean cachedBlur,cachedIme;
    private MaterialMode cachedMode;

    GlassSurface(Context c) {
        super(c);
        setOrientation(VERTICAL);
        setWillNotDraw(false);
        accent=Build.VERSION.SDK_INT>=31 ? c.getColor(android.R.color.system_accent1_400) : 0xffa487e8;
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(dp(.65f));
    }

    void setImeSurface(boolean enabled){
        if(imeSurface!=enabled){imeSurface=enabled;invalidate();}
    }
    void setMaterial(MaterialMode m, boolean blur) {
        if(mode!=m || nativeBlur!=blur) { mode=m; nativeBlur=blur; invalidate(); }
    }
    boolean saver() {
        PowerManager p=(PowerManager)getContext().getSystemService(Context.POWER_SERVICE);
        return p!=null && p.isPowerSaveMode();
    }
    String activeDescription() {
        if(mode==MaterialMode.FROST) return nativeBlur ? "Blur do sistema" : "Frosted · local";
        if(mode==MaterialMode.LENS) return Build.VERSION.SDK_INT>=33 && isHardwareAccelerated() && !saver() && !shaderFailed
                ? "AGSL · padrão local" : "Shader · fallback";
        return saver() || !ValueAnimator.areAnimatorsEnabled() ? "Aurora · estático" : "Aurora · dinâmico";
    }
    private float dp(float n) { return n*getResources().getDisplayMetrics().density; }
    private static int mix(int a,int b,float s) {
        return Color.rgb(Math.round(Color.red(a)*(1-s)+Color.red(b)*s),Math.round(Color.green(a)*(1-s)+Color.green(b)*s),Math.round(Color.blue(a)*(1-s)+Color.blue(b)*s));
    }
    private static int alpha(int c,int a){return (c&0xffffff)|(a<<24);}

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        int w=getWidth(), h=getHeight();
        if(w<=0||h<=0) return;
        float corner=Math.min(dp(16),h*.22f);
        if(cachedWidth!=w||cachedHeight!=h||cachedMode!=mode||cachedBlur!=nativeBlur||cachedIme!=imeSurface) {
            int a=mode==MaterialMode.FROST&&nativeBlur?155:255;
            base.setShader(new LinearGradient(0,0,w,h,alpha(mix(0xff291642,accent,.13f),a),
                    alpha(mix(0xff1c102e,accent,.035f),a),Shader.TileMode.CLAMP));
            rim.setShader(new LinearGradient(0,0,w,h,new int[]{0x64EAD8FF,0x15D3B6F8,0x12D9BFFF},null,Shader.TileMode.CLAMP));
            glow.setShader(new RadialGradient(w*.5f,h*.35f,Math.max(w,h)*.55f,
                    new int[]{0x659677E8,0x10B68AEA,0x00B68AEA},null,Shader.TileMode.CLAMP));
            auroraClip.reset();
            float bot=imeSurface?0:corner;
            auroraClip.addRoundRect(0,0,w,h,new float[]{corner,corner,corner,corner,bot,bot,bot,bot},android.graphics.Path.Direction.CW);
            cachedWidth=w;cachedHeight=h;cachedMode=mode;cachedBlur=nativeBlur;cachedIme=imeSurface;
        }
        boolean drawShader=mode==MaterialMode.LENS&&Build.VERSION.SDK_INT>=33&&c.isHardwareAccelerated()&&!saver()&&!shaderFailed;
        if(drawShader) {
            try {
                if(lens==null)lens=Api33.create();
                Api33.draw(lens,c,w,h,corner,imeSurface?0:corner,accent);
            }catch(RuntimeException|LinkageError ex){shaderFailed=true;lens=null;drawShader=false;}
        }
        if(!drawShader) c.drawPath(auroraClip,base);
        if(mode==MaterialMode.AURORA) {
            boolean animate=!saver()&&ValueAnimator.areAnimatorsEnabled();
            float move=animate?(float)Math.sin(SystemClock.uptimeMillis()%10000L/10000.0*Math.PI*2)*w*.20f:0;
            int save=c.save();
            c.clipPath(auroraClip);
            c.translate(move,0);
            c.drawRect(-w,0,w*2,h,glow);
            c.restoreToCount(save);
            if(animate&&isShown()&&getWindowVisibility()==VISIBLE) postInvalidateDelayed(67);
        }
        c.drawPath(auroraClip,rim);
    }

    private static final class Api33 {
        // A synthetic colour field owned by this app is sampled along the rounded SDF rim.
        // No screenshot or sampling of another app occurs.
        private static final String SOURCE=
          "uniform float2 size; uniform float radius; uniform float bottomRadius; uniform float3 accent;"
          +"float3 pattern(float2 uv){"
          +"float stripes=0.5+0.5*sin(uv.x*20.0+uv.y*8.0);"
          +"float2 q=uv-float2(0.78,0.10); float glow=exp(-7.0*dot(q,q));"
          +"float3 violet=mix(accent,float3(0.46,0.23,0.75),0.58);return mix(float3(0.10,0.045,0.19),violet,0.08+0.07*stripes+0.20*glow);}"
          +"half4 main(float2 p){"
          +"float rad=p.y<size.y*0.5?radius:bottomRadius;float2 q=abs(p-size*0.5)-(size*0.5-float2(rad));"
          +"float d=length(max(q,float2(0.0)))+min(max(q.x,q.y),0.0)-rad;"
          +"float e=clamp(1.0+d/max(radius,1.0),0.0,1.0);"
          +"float2 n=sign(p-size*0.5)*max(q,float2(0.001));"
          +"n=n/max(length(n),0.001);"
          +"float2 uv=p/size;float2 off=n*e*e*0.085;"
          +"float3 color=pattern(clamp(uv-off,float2(0.0),float2(1.0)));"
          +"color.r=pattern(clamp(uv-off*1.13,float2(0.0),float2(1.0))).r;"
          +"color.b=pattern(clamp(uv-off*0.86,float2(0.0),float2(1.0))).b;"
          +"color=mix(color,float3(1.0),e*e*(0.04+0.09*(1.0-uv.y)));"
          +"float a=1.0-smoothstep(-1.0,0.5,d);return half4(half3(color*a),half(a));}";
        final RuntimeShader shader=new RuntimeShader(SOURCE);
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        static Object create(){return new Api33();}
        static void draw(Object instance,Canvas c,int w,int h,float r,float bot,int a) {
            Api33 s=(Api33)instance;
            s.shader.setFloatUniform("size",(float)w,(float)h);
            s.shader.setFloatUniform("radius",r);
            s.shader.setFloatUniform("bottomRadius",bot);
            s.shader.setFloatUniform("accent",Color.red(a)/255f,Color.green(a)/255f,Color.blue(a)/255f);
            s.paint.setShader(s.shader);c.drawRect(0,0,w,h,s.paint);
        }
    }
}

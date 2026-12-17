package com.akshaykadam.pixelboard.extension.keyboard;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.View;
import java.lang.ref.WeakReference;

/**
 * Original glass rendering for the keyboard's own background. No screenshots, view capture,
 * input inspection, sensor permissions or access to another application's surfaces.
 */
final class ExperimentalGlassSurface extends Drawable implements KeyboardThemeColors.ModOwnedDrawable {
    private final GlassMode mode;
    private final WeakReference<View> owner;
    private final int baseColor;
    private final int accent;
    private final boolean motion;
    private final float density;
    private final boolean windowBlur;
    private final Drawable themeSource;
    private Bitmap localTexture;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sheen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int opacity = 255;
    private Object lens;
    private boolean shaderFailed;

    ExperimentalGlassSurface(View view, GlassMode requested, int themeColor, boolean windowBlur, Drawable source) {
        owner = new WeakReference<>(view);
        Context context = view.getContext();
        PowerManager power = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        boolean saver = power != null && power.isPowerSaveMode();
        mode = GlassMode.effective(requested, Build.VERSION.SDK_INT,
                view.isHardwareAccelerated(), saver);
        baseColor = themeColor == 0 ? 0xff262039 : themeColor | 0xff000000;
        accent = Build.VERSION.SDK_INT >= 31
                ? context.getColor(android.R.color.system_accent1_600) : 0xff8062ba;
        density = view.getResources().getDisplayMetrics().density;
        motion = !saver && ValueAnimator.areAnimatorsEnabled();
        this.windowBlur = windowBlur;
        this.themeSource = cloneSource(source, context);
    }

    private static Drawable cloneSource(Drawable source, Context context) {
        try {
            Drawable.ConstantState state = source == null ? null : source.getConstantState();
            return state == null ? null : state.newDrawable(context.getResources()).mutate();
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private Bitmap renderThemeTexture(Rect bounds) {
        // Only the selected theme's standalone drawable; never render a View hierarchy.
        int width = Math.max(1, Math.min(512, bounds.width()));
        int height = Math.max(1, Math.min(256, bounds.height()));
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        if (themeSource != null) {
            try {
                themeSource.setBounds(0, 0, width, height);
                themeSource.draw(new Canvas(bitmap));
            } catch (RuntimeException ignored) {
                bitmap.eraseColor(Color.TRANSPARENT);
            }
        }
        return bitmap;
    }

    @Override protected void onBoundsChange(Rect bounds) {
        super.onBoundsChange(bounds);
        if (bounds.isEmpty()) return;
        if (mode == GlassMode.LENS) {
            localTexture = null;
            lens = null;
        }
        int top = mix(baseColor, accent, 0.22f);
        int bottom = mix(baseColor, accent, 0.10f);
        int alpha = mode == GlassMode.FROSTED && windowBlur ? 195 : 249;
        fill.setShader(new LinearGradient(0, bounds.top, 0, bounds.bottom,
                withAlpha(top, alpha), withAlpha(bottom, alpha), Shader.TileMode.CLAMP));
        rim.setShader(new LinearGradient(bounds.left, bounds.top, bounds.right, bounds.bottom,
                0x8cffffff, 0x10ffffff, Shader.TileMode.CLAMP));
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(Math.max(1f, density * 0.8f));
        sheen.setShader(new LinearGradient(0, bounds.top, 0, bounds.bottom,
                0x26ffffff, 0x00ffffff, Shader.TileMode.CLAMP));
    }

    @Override public void draw(Canvas canvas) {
        Rect b = getBounds();
        if (b.isEmpty()) return;
        float radius = Math.min(20f * density, b.height() * 0.12f);
        int save = canvas.save();
        try {
            canvas.clipRect(b);
            fill.setAlpha(opacity);
            boolean rendered = false;
            if (mode == GlassMode.LENS && Build.VERSION.SDK_INT >= 33
                    && canvas.isHardwareAccelerated() && !shaderFailed) {
                try {
                    if (lens == null) {
                        localTexture = renderThemeTexture(b);
                        lens = Api33.create(localTexture, b);
                    }
                    Api33.draw(lens, canvas, b, radius, baseColor, accent, opacity);
                    rendered = true;
                } catch (RuntimeException | LinkageError ignored) {
                    shaderFailed = true;
                    lens = null;
                    android.util.Log.w("PixelBoardGlass", "Local glass shader unavailable; using gradient");
                }
            }
            if (!rendered) {
                canvas.drawRoundRect(b.left, b.top, b.right, b.bottom, radius, radius, fill);
                if (mode == GlassMode.AURORA) {
                    // Cached base gradient; a low-frequency translated sheen adds movement.
                    float phase = motion ? (SystemClock.uptimeMillis() % 8000L) / 8000f : 0.25f;
                    float x = b.left + b.width() * (0.5f + 0.38f
                            * (float) Math.sin(phase * Math.PI * 2));
                    canvas.drawOval(x - b.width() * 0.45f, b.top,
                            x + b.width() * 0.45f, b.bottom * 0.75f + b.top * 0.25f, sheen);
                }
            }
            float inset = rim.getStrokeWidth() / 2f;
            rim.setAlpha(opacity);
            canvas.drawRoundRect(b.left + inset, b.top + inset, b.right - inset,
                    b.bottom - inset, radius, radius, rim);
        } finally {
            canvas.restoreToCount(save);
        }
        View view = owner.get();
        if (mode == GlassMode.AURORA && motion && isVisible() && getCallback() != null
                && view != null && view.isShown() && view.isAttachedToWindow()
                && view.getWindowVisibility() == View.VISIBLE) {
            unscheduleSelf(nextFrame);
            scheduleSelf(nextFrame, SystemClock.uptimeMillis() + 67L);
        }
    }

    private final Runnable nextFrame = this::invalidateIfShown;

    private void invalidateIfShown() {
        View view = owner.get();
        if (view != null && view.isShown() && view.isAttachedToWindow()
                && view.getWindowVisibility() == View.VISIBLE) invalidateSelf();
    }

    @Override public boolean setVisible(boolean visible, boolean restart) {
        if (!visible) unscheduleSelf(nextFrame);
        return super.setVisible(visible, restart);
    }

    @Override public void setAlpha(int alpha) {
        opacity = alpha;
        invalidateSelf();
    }
    @Override public void setColorFilter(ColorFilter filter) {
        fill.setColorFilter(filter);
        invalidateSelf();
    }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }

    static int mix(int a, int b, float amount) {
        return Color.rgb(Math.round(Color.red(a) * (1 - amount) + Color.red(b) * amount),
                Math.round(Color.green(a) * (1 - amount) + Color.green(b) * amount),
                Math.round(Color.blue(a) * (1 - amount) + Color.blue(b) * amount));
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00ffffff) | (alpha << 24);
    }

    /** API 33 isolated so older devices do not resolve RuntimeShader during class verification. */
    private static final class Api33 {
        // SDF-like edge band. Refracts a local theme texture and procedural colour field, not app content.
        private static final String SOURCE =
                "uniform float2 size; uniform float radius; uniform float opacity;"
                + "uniform shader texture; uniform float3 base; uniform float3 accent;"
                + "float3 field(float2 uv) {"
                + " float wave = 0.5 + 0.5*sin(6.0*uv.x + 3.0*uv.y);"
                + " float glow = exp(-5.0*dot(uv-float2(0.67,0.18),uv-float2(0.67,0.18)));"
                + " float3 generated=mix(base,accent,0.12+0.18*wave+0.16*glow);"
                + " half4 tex=texture.eval(uv*size);"
                + " return mix(generated, float3(tex.rgb)+generated*(1.0-float(tex.a)),0.75); }"
                + "half4 main(float2 p) {"
                + " float2 q=abs(p-size*0.5)-(size*0.5-float2(radius));"
                + " float d=length(max(q,float2(0.0)))+min(max(q.x,q.y),0.0)-radius;"
                + " float edge=clamp(1.0+d/max(radius,1.0),0.0,1.0);"
                + " float2 normal=sign(p-size*0.5)*max(q,float2(0.001));"
                + " normal=normal/max(length(normal),0.001);"
                + " float2 uv=p/size; float2 delta=normal*edge*edge*0.055;"
                + " float3 c=field(clamp(uv-delta,0.0,1.0));"
                + " c.r=field(clamp(uv-delta*1.10,0.0,1.0)).r;"
                + " c.b=field(clamp(uv-delta*0.90,0.0,1.0)).b;"
                + " c=mix(c,float3(1.0),edge*edge*(0.07+0.11*(1.0-uv.y)));"
                + " float a=opacity*(1.0-smoothstep(-1.0,0.5,d));"
                + " return half4(half3(c*a),half(a)); }";

        private final RuntimeShader shader = new RuntimeShader(SOURCE);
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        static Object create(Bitmap localTexture, Rect bounds) {
            Api33 state = new Api33();
            BitmapShader texture = new BitmapShader(localTexture,
                    Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            Matrix transform = new Matrix();
            transform.setScale(bounds.width() / (float) localTexture.getWidth(),
                    bounds.height() / (float) localTexture.getHeight());
            texture.setLocalMatrix(transform);
            texture.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);
            state.shader.setInputShader("texture", texture);
            return state;
        }

        static void draw(Object instance, Canvas canvas, Rect b, float radius,
                int base, int accent, int alpha) {
            Api33 state = (Api33) instance;
            state.shader.setFloatUniform("size", (float) b.width(), (float) b.height());
            state.shader.setFloatUniform("radius", radius);
            state.shader.setFloatUniform("opacity", alpha / 255f);
            setRgb(state.shader, "base", base);
            setRgb(state.shader, "accent", accent);
            state.paint.setShader(state.shader);
            int save = canvas.save();
            try {
                canvas.translate(b.left, b.top);
                canvas.drawRect(0, 0, b.width(), b.height(), state.paint);
            } finally {
                canvas.restoreToCount(save);
            }
        }

        private static void setRgb(RuntimeShader shader, String name, int color) {
            shader.setFloatUniform(name, Color.red(color) / 255f,
                    Color.green(color) / 255f, Color.blue(color) / 255f);
        }
    }
}

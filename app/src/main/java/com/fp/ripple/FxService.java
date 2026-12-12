package com.fp.ripple;

import android.accessibilityservice.AccessibilityService;
import android.animation.*;
import android.app.KeyguardManager;
import android.content.*;
import android.graphics.*;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.view.animation.LinearInterpolator;

public class FxService extends AccessibilityService {
    static FxService me;
    Fx view;

    final BroadcastReceiver rx = new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
            String a = i.getAction();
            if (Intent.ACTION_SCREEN_OFF.equals(a)) hide();
            else if (Intent.ACTION_USER_PRESENT.equals(a)) play();
            else if (getSystemService(KeyguardManager.class).isKeyguardLocked()) show();
        }
    };

    @Override protected void onServiceConnected() {
        me = this;
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_ON);
        f.addAction(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_USER_PRESENT);
        registerReceiver(rx, f);
    }

    @Override public boolean onUnbind(Intent i) {
        unregisterReceiver(rx);
        hide();
        me = null;
        return false;
    }

    public void onAccessibilityEvent(AccessibilityEvent e) {}
    public void onInterrupt() {}

    void show() {
        if (view != null) return;
        view = new Fx(this);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(-1, -1,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
              | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
              | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
              | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT);
        if (android.os.Build.VERSION.SDK_INT >= 30) p.setFitInsetsTypes(0);
        getSystemService(WindowManager.class).addView(view, p);
    }

    void hide() {
        if (view == null) return;
        if (view.anim != null) {
            view.anim.removeAllListeners();
            view.anim.cancel();
        }
        getSystemService(WindowManager.class).removeView(view);
        view = null;
    }

    void play() {
        hide();
        show();
        view.start(this::hide);
    }

    static class Fx extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final float yPos;
        ValueAnimator anim;
        float t = -1;

        Fx(Context c) {
            super(c);
            yPos = c.getSharedPreferences("fx", 0).getInt("y", 86) / 100f;
        }

        void start(Runnable done) {
            anim = ValueAnimator.ofFloat(0, 850);
            anim.setDuration(850);
            anim.setInterpolator(new LinearInterpolator());
            anim.addUpdateListener(a -> { t = (float) a.getAnimatedValue(); invalidate(); });
            anim.addListener(new AnimatorListenerAdapter() {
                public void onAnimationEnd(Animator a) { done.run(); }
            });
            anim.start();
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), x = w / 2, y = getHeight() * yPos, base = w * .07f;
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            if (t < 0) {                       // idle white ring
                p.setColor(0xFFFFFFFF);
                p.setStrokeWidth(w * .008f);
                c.drawCircle(x, y, base, p);
                return;
            }
            float left = 1 - Math.min(t / 600f, 1);
            float r = base + w * .23f * (1 - left * left * left);
            float fade = t < 600 ? 1 : Math.max(0, 1 - (t - 600) / 250f);

            // glass bubble with bright rim
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFF000000);
            p.setAlpha((int) (255 * fade));
            p.setShader(new RadialGradient(x, y, r * 1.2f,
                new int[]{0x00000000, 0x30103000, 0x40F0FFB0, 0xE6F8FFC8, 0x00F0FFB0},
                new float[]{0f, .5f, .72f, .83f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(x, y, r * 1.2f, p);
            p.setShader(null);

            // inner ring and reflection
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(w * .012f);
            p.setColor(0xFFF0FFC0);
            p.setAlpha((int) (90 * fade));
            c.drawCircle(x, y, r * .55f, p);
            p.setAlpha((int) (140 * fade));
            c.drawArc(x - r * .7f, y - r * .7f, x + r * .7f, y + r * .7f, 230, 80, false, p);

            if (t < 150) {                     // press flash
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xFFFFFFFF);
                p.setAlpha((int) (255 * (1 - t / 150)));
                c.drawCircle(x, y, base, p);
            }
        }
    }
}

package it.tony.litelauncher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;

import java.util.Calendar;
import java.util.Random;

/** Ritocchi estetici: stagioni, colore che segue l'ora, riflesso sulla selezione, carattere dell'orologio. */
final class Effects {

    private Effects() {
    }

    // ------------------------------------------------------------------ stagioni

    static final int OFF = 0, WINTER = 1, SPRING = 2, SUMMER = 3, AUTUMN = 4;
    static final String[] SEASON_NAMES = {"Spento", "Inverno", "Primavera", "Estate", "Autunno"};

    /** Stagione dal calendario: dicembre-febbraio inverno, poi a gruppi di tre mesi. */
    static int seasonNow() {
        int m = Calendar.getInstance().get(Calendar.MONTH); // 0 = gennaio
        if (m == 11 || m <= 1) return WINTER;
        if (m <= 4) return SPRING;
        if (m <= 7) return SUMMER;
        return AUTUMN;
    }

    /** pref: -1 automatico, 0 spento, 1..4 stagione fissa. */
    static int season(int pref) {
        return pref < 0 ? seasonNow() : pref;
    }

    /** Neve sulle cime più alte: disegnata sopra la catena di montagne più lontana. */
    static void snowCaps(Canvas c, int w, float[] ridgeY, float snowLine, int color) {
        Path p = new Path();
        boolean open = false;
        Random r = new Random(11);
        for (int x = 0; x < ridgeY.length; x++) {
            float y = ridgeY[x];
            // limite della neve frastagliato
            float line = snowLine + (float) Math.sin(x * 0.09) * 3 + r.nextFloat() * 2;
            if (y < line) {
                if (!open) {
                    p.moveTo(x * 2, line);
                    open = true;
                }
                p.lineTo(x * 2, y);
            } else if (open) {
                p.lineTo(x * 2, line);
                p.close();
                open = false;
            }
        }
        if (open) {
            p.lineTo(w, snowLine);
            p.close();
        }
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        c.drawPath(p, paint);
    }

    /**
     * Particelle che cadono davanti al paesaggio: neve d'inverno, petali in primavera,
     * lucciole nelle notti d'estate, foglie in autunno. Si ferma quando la Home non è visibile.
     */
    static final class FallView extends View {
        private int season = OFF;
        private boolean night;
        private boolean running;
        private float[] px, py, ps, pv, pa, pr;
        private int n;
        private long last;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Random rnd = new Random();
        private final RectF oval = new RectF();

        FallView(Context c) {
            super(c);
            setWillNotDraw(false);
        }

        void setSeason(int s, boolean isNight) {
            if (s == season && isNight == night && px != null) return;
            season = s;
            night = isNight;
            switch (s) {
                case WINTER:
                    n = 55;
                    break;
                case SPRING:
                    n = 26;
                    break;
                case SUMMER:
                    n = isNight ? 22 : 0;
                    break;
                case AUTUMN:
                    n = 18;
                    break;
                default:
                    n = 0;
            }
            px = new float[n];
            py = new float[n];
            ps = new float[n];
            pv = new float[n];
            pa = new float[n];
            pr = new float[n];
            for (int i = 0; i < n; i++) seed(i, true);
            invalidate();
        }

        void setRunning(boolean r) {
            running = r;
            last = 0;
            if (r) invalidate();
        }

        private void seed(int i, boolean anywhere) {
            px[i] = rnd.nextFloat();
            py[i] = anywhere ? rnd.nextFloat() : -0.05f;
            ps[i] = 0.4f + rnd.nextFloat();              // grandezza / profondità
            pv[i] = 0.02f + rnd.nextFloat() * 0.03f;     // velocità (schermi al secondo)
            pa[i] = rnd.nextFloat() * 6.28f;             // fase dell'ondeggiamento
            pr[i] = rnd.nextFloat() * 360f;              // rotazione (foglie, petali)
        }

        @Override
        protected void onDraw(Canvas c) {
            if (n == 0) return;
            int w = getWidth(), h = getHeight();
            long now = SystemClock.uptimeMillis();
            float dt = last == 0 ? 0 : Math.min(0.1f, (now - last) / 1000f);
            last = now;
            float t = now / 1000f;
            float unit = w / 960f;
            for (int i = 0; i < n; i++) {
                if (season == SUMMER) {
                    // lucciole: vagano lente nella parte bassa e pulsano
                    px[i] += (float) Math.sin(t * 0.3 + pa[i]) * 0.004f * dt * 10;
                    py[i] += (float) Math.cos(t * 0.25 + pa[i] * 1.3) * 0.003f * dt * 10;
                    if (py[i] < 0.55f) py[i] = 0.55f;
                    if (py[i] > 0.98f) py[i] = 0.98f;
                    if (px[i] < 0) px[i] += 1;
                    if (px[i] > 1) px[i] -= 1;
                    float glow = 0.5f + 0.5f * (float) Math.sin(t * 1.7 + pa[i] * 3);
                    float x = px[i] * w, y = py[i] * h, r = (2.2f + ps[i] * 2) * unit;
                    paint.setShader(new RadialGradient(x, y, r * 4,
                            new int[]{Color.argb((int) (150 * glow), 220, 255, 140), Color.argb(0, 220, 255, 140)},
                            null, Shader.TileMode.CLAMP));
                    c.drawCircle(x, y, r * 4, paint);
                    paint.setShader(null);
                    paint.setColor(Color.argb((int) (230 * glow), 245, 255, 190));
                    c.drawCircle(x, y, r * 0.7f, paint);
                    continue;
                }
                py[i] += pv[i] * ps[i] * dt * (season == WINTER ? 1f : 0.8f);
                px[i] += (float) Math.sin(t * 0.8 + pa[i]) * 0.012f * dt;
                pr[i] += dt * 40 * (pa[i] > 3 ? 1 : -1);
                if (py[i] > 1.05f) seed(i, false);
                float x = px[i] * w, y = py[i] * h;
                if (season == WINTER) {
                    paint.setColor(Color.argb((int) (120 + 110 * (ps[i] - 0.4f)), 255, 255, 255));
                    c.drawCircle(x, y, (1.4f + ps[i] * 2.6f) * unit, paint);
                } else {
                    boolean leaf = season == AUTUMN;
                    int[] cols = leaf ? new int[]{0xE6D9622B, 0xE6E89A2E, 0xE6B5452A, 0xE6C97B22}
                            : new int[]{0xD9F7C6D9, 0xD9FFDDE8, 0xD9F2A9C6};
                    paint.setColor(cols[i % cols.length]);
                    float s = (leaf ? 7 : 5) * (0.6f + ps[i] * 0.6f) * unit;
                    c.save();
                    c.rotate(pr[i], x, y);
                    // la rotazione su sé stessa schiaccia la forma: sembra che giri nell'aria
                    float squash = 0.35f + 0.65f * Math.abs((float) Math.cos(Math.toRadians(pr[i] * 2)));
                    oval.set(x - s, y - s * 0.55f * squash, x + s, y + s * 0.55f * squash);
                    c.drawOval(oval, paint);
                    c.restore();
                }
            }
            // 25 fotogrammi al secondo bastano per la neve e lasciano respirare il processore del TV
            if (running) postInvalidateDelayed(40);
        }
    }

    // ------------------------------------------------------------------ colore che segue l'ora

    /** Colore del bordo di selezione: pesca all'alba, azzurro di giorno, corallo al tramonto, lavanda di notte. */
    static int accent(int minute, int sunrise, int sunset) {
        if (minute >= sunrise - 60 && minute < sunrise + 60) return 0xFFFFC08A;
        if (minute >= sunrise + 60 && minute < sunset - 60) return 0xFF9FD8FF;
        if (minute >= sunset - 60 && minute < sunset + 60) return 0xFFFF9F86;
        return 0xFFB6C2FF;
    }

    static int minuteNow() {
        Calendar c = Calendar.getInstance();
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
    }

    // ------------------------------------------------------------------ riflesso sulla selezione

    /** Fascia di luce diagonale che attraversa la scheda una volta, dentro i suoi angoli arrotondati. */
    static final class ShineDrawable extends Drawable {
        private final float radius;
        private float progress = -1f;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clip = new Path();
        private final RectF rf = new RectF();

        ShineDrawable(float radius) {
            this.radius = radius;
        }

        void setProgress(float p) {
            progress = p;
            invalidateSelf();
        }

        @Override
        public void draw(Canvas c) {
            if (progress < 0 || progress > 1) return;
            Rect b = getBounds();
            float w = b.width(), h = b.height();
            float band = Math.max(w, h) * 0.45f;
            float cx = b.left - band + (w + band * 2) * progress;
            paint.setShader(new LinearGradient(cx - band, b.top, cx + band, b.bottom,
                    new int[]{0x00FFFFFF, 0x55FFFFFF, 0x00FFFFFF}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            clip.reset();
            rf.set(b);
            clip.addRoundRect(rf, radius, radius, Path.Direction.CW);
            c.save();
            c.clipPath(clip);
            c.drawRect(b, paint);
            c.restore();
        }

        @Override
        public void setAlpha(int alpha) {
        }

        @Override
        public void setColorFilter(ColorFilter cf) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    // ------------------------------------------------------------------ carattere dell'orologio

    static final String[] FONT_NAMES = {"Sottile", "Arrotondato", "Leggero", "Elegante", "Stretto"};

    static Typeface clockFont(Context ctx, int idx) {
        switch (idx) {
            case 1:
                if (android.os.Build.VERSION.SDK_INT < 26) return Typeface.create("sans-serif-light", Typeface.NORMAL);
                try {
                    return new Typeface.Builder(ctx.getAssets(), "fonts/Quicksand.ttf")
                            .setFontVariationSettings("'wght' 300").build();
                } catch (Throwable e) {
                    return Typeface.create("sans-serif-light", Typeface.NORMAL);
                }
            case 2:
                return Typeface.create("sans-serif-light", Typeface.NORMAL);
            case 3:
                return Typeface.create("serif", Typeface.NORMAL);
            case 4:
                return Typeface.create("sans-serif-condensed-light", Typeface.NORMAL);
            default:
                return Typeface.create("sans-serif-thin", Typeface.NORMAL);
        }
    }
}

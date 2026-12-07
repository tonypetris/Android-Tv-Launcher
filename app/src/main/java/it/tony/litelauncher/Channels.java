package it.tony.litelauncher;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.tv.TvContract;
import android.net.Uri;
import android.util.Log;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Canali del digitale terrestre / satellite che il TV ha sintonizzato. Li legge dall'archivio
 * comune di Android TV (serve READ_TV_LISTINGS, lo stesso permesso di "Continua a guardare").
 */
final class Channels {

    static final class Channel {
        long id;
        String number;   // "1", "5", "501"
        String name;     // "Rai 1 HD"
        int sortKey;
    }

    private Channels() {
    }

    /** Tutti i canali TV (niente radio), ordinati per numero. null se non si possono leggere. */
    static List<Channel> load(Context ctx) {
        if (!WatchNext.granted(ctx)) return null;
        String[] cols = {
                TvContract.Channels._ID,
                TvContract.Channels.COLUMN_DISPLAY_NUMBER,
                TvContract.Channels.COLUMN_DISPLAY_NAME,
                TvContract.Channels.COLUMN_SERVICE_TYPE,
                TvContract.Channels.COLUMN_BROWSABLE,
        };
        List<Channel> out = new ArrayList<>();
        int all = 0;
        try (Cursor c = ctx.getContentResolver().query(TvContract.Channels.CONTENT_URI, cols, null, null, null)) {
            if (c == null) return out;
            while (c.moveToNext()) {
                all++;
                String type = c.getString(3);
                if (TvContract.Channels.SERVICE_TYPE_AUDIO.equals(type)) continue; // radio
                String name = c.getString(2);
                if (name == null || name.trim().isEmpty()) continue;
                Channel ch = new Channel();
                ch.id = c.getLong(0);
                ch.number = c.getString(1) != null ? c.getString(1).trim() : "";
                ch.name = name.trim();
                ch.sortKey = sortKey(ch.number);
                out.add(ch);
            }
        } catch (Exception e) {
            Log.w("LiteLauncher", "canali: lettura non riuscita", e);
            return null;
        }
        Collections.sort(out, (a, b) -> a.sortKey != b.sortKey ? Integer.compare(a.sortKey, b.sortKey)
                : a.name.compareToIgnoreCase(b.name));
        Log.i("LiteLauncher", "canali: " + all + " nell'archivio, " + out.size() + " TV");
        return out;
    }

    private static int sortKey(String n) {
        try {
            String d = n.replaceAll("[^0-9].*$", "");
            return d.isEmpty() ? Integer.MAX_VALUE : Integer.parseInt(d);
        } catch (Exception e) {
            return Integer.MAX_VALUE;
        }
    }

    static Intent intent(long id) {
        return new Intent(Intent.ACTION_VIEW, TvContract.buildChannelUri(id))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }

    /** Logo del canale, se il TV lo ha (molti Philips non lo salvano). */
    static Bitmap logo(Context ctx, long id, int maxH) {
        try (InputStream in = ctx.getContentResolver().openInputStream(TvContract.buildChannelLogoUri(id))) {
            if (in == null) return null;
            Bitmap b = BitmapFactory.decodeStream(in);
            if (b == null || b.getHeight() <= maxH) return b;
            int w = Math.max(1, b.getWidth() * maxH / b.getHeight());
            return Bitmap.createScaledBitmap(b, w, maxH, true);
        } catch (Throwable e) {
            return null;
        }
    }

    static Uri uri() {
        return TvContract.Channels.CONTENT_URI;
    }
}

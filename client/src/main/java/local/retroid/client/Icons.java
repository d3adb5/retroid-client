package local.retroid.client;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import local.retroid.client.protocol.TabProtocol;

/**
 * A tab's named icons (version 3): images drawn as sent, or glyphs the panel tints to its text colour. Made once per
 * process by {@link PanelTabService#icons}, sent in the first CONTENT after each SHOW.
 */
public final class Icons {
    private final Map<String, Object> images = new LinkedHashMap<>();
    private final List<String> tinted = new ArrayList<>();

    /** Drawn as sent (state dots, covers). */
    public Icons put(String name, Bitmap image) {
        images.put(name, image);
        return this;
    }

    /** PNG or JPEG bytes, drawn as sent. */
    public Icons put(String name, byte[] image) {
        images.put(name, image);
        return this;
    }

    /** A glyph (white on transparent) the panel draws in its text colour. */
    public Icons tinted(String name, Bitmap image) {
        put(name, image);
        tinted.add(name);
        return this;
    }

    public Icons tinted(String name, byte[] image) {
        put(name, image);
        tinted.add(name);
        return this;
    }

    /** A drawable resource rendered at {@code sizePx} (at most 256) and sent as PNG. */
    public Icons drawable(Context context, String name, int resId, int sizePx, boolean tint) {
        byte[] png = png(render(context.getDrawable(resId), sizePx));
        return tint ? tinted(name, png) : put(name, png);
    }

    /** {@code drawable} drawn into a square bitmap. */
    public static Bitmap render(Drawable drawable, int sizePx) {
        Bitmap bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        drawable.setBounds(0, 0, sizePx, sizePx);
        drawable.draw(new Canvas(bitmap));
        return bitmap;
    }

    public static byte[] png(Bitmap bitmap) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        return out.toByteArray();
    }

    /** Adds {@code icons} and, if any glyph, {@code tinted} to a CONTENT's data. */
    public void writeTo(Bundle data) {
        Bundle icons = new Bundle();
        for (Map.Entry<String, Object> e : images.entrySet()) {
            if (e.getValue() instanceof byte[]) {
                icons.putByteArray(e.getKey(), (byte[]) e.getValue());
            } else {
                icons.putParcelable(e.getKey(), (Bitmap) e.getValue());
            }
        }
        data.putBundle(TabProtocol.KEY_ICONS, icons);
        if (!tinted.isEmpty()) {
            data.putStringArray(TabProtocol.KEY_TINTED, tinted.toArray(new String[0]));
        }
    }
}

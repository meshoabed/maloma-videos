package eg.meshoabed.maloma;

import android.content.Context;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/**
 * محتوى تبويب الدروس: ملف JSON واحد في assets.
 * تغيير الدروس = تغيير الملف، مش تعديل في الشاشة.
 */
public final class Lesson {

    private static final String TAG = "MalomaVideos";
    private static final String ASSET = "lessons.json";
    private static String cached;

    private Lesson() {
    }

    /** الـ JSON زي ما هو، عشان يتحقن في صفحة الدروس. */
    public static String rawJson(Context ctx) {
        if (cached != null) {
            return cached;
        }
        try {
            InputStream in = ctx.getAssets().open(ASSET);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            in.close();
            String json = new String(out.toByteArray(), "UTF-8").trim();
            if (!json.startsWith("{")) {
                throw new IllegalStateException(ASSET + " must be a JSON object");
            }
            cached = json;
        } catch (Exception e) {
            Log.e(TAG, "cannot read " + ASSET, e);
            cached = "{\"lessons\":[]}";
        }
        return cached;
    }
}

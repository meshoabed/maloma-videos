package eg.meshoabed.maloma;

import android.content.Context;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/**
 * كورس جافا المختصر: ملف JSON واحد في assets.
 * تغيير الدروس = تغيير الملف، مش تعديل في الشاشة.
 */
final class JavaCourse {

    private static final String TAG = "MalomaVideos";
    private static final String ASSET = "java-course.json";
    private static String cached;

    private JavaCourse() {
    }

    /** الـ JSON زي ما هو، عشان يتحقن في صفحة جافا. */
    static String rawJson(Context ctx) {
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

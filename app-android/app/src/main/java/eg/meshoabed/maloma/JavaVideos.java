package eg.meshoabed.maloma;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * فيديوهات جافا: ليستة واحدة على الموقع، جنب الفيديوهات نفسها.
 * أي درس جديد يتضاف في الليستة بيظهر في التطبيق من غير تحديث.
 * مفيش أرقام هنا: العنوان والمدة بس.
 */
final class JavaVideos {

    private static final String TAG = "MalomaVideos";
    static final String LIST_URL = "https://meshoabed.github.io/maloma-videos/java/videos.json";

    private static String cached;

    private JavaVideos() {
    }

    /** آخر ليستة معروفة، ولو مفيش بترجّع ليستة فاضية. */
    static String cachedJson() {
        return cached != null ? cached : empty();
    }

    static String empty() {
        return "{\"videos\":[]}";
    }

    /** بتجيب الليستة من الموقع. لازم تتنادى من ثريد مش الـ UI. */
    static String refresh() {
        String body = httpGet(LIST_URL);
        if (body == null) {
            return cachedJson();
        }
        String json = parse(body);
        if (!empty().equals(json)) {
            cached = json;
        }
        return json;
    }

    /**
     * بتحوّل ليستة الموقع لشكل الصفحة بتاخده.
     * أي عنصر ناقص عنوانه أو ملفه بيتشال، عشان الصفحة ما تعرضش كارت مكسور.
     */
    static String parse(String body) {
        if (body == null) {
            return empty();
        }
        JSONArray out = new JSONArray();
        try {
            JSONObject root = new JSONObject(body);
            JSONArray list = root.optJSONArray("videos");
            if (list == null) {
                return empty();
            }
            for (int i = 0; i < list.length(); i++) {
                JSONObject v = list.optJSONObject(i);
                if (v == null) {
                    continue;
                }
                String title = v.optString("title").trim();
                String dir = v.optString("dir").trim();
                String file = v.optString("file").trim();
                if (title.isEmpty() || dir.isEmpty() || file.isEmpty()) {
                    Log.w(TAG, "skipping an incomplete java video entry");
                    continue;
                }
                JSONObject item = new JSONObject();
                item.put("title", title);
                item.put("dir", dir);
                item.put("file", file);
                item.put("poster", v.optString("poster").trim());
                item.put("duration", v.optString("duration").trim());
                out.put(item);
            }
            JSONObject result = new JSONObject();
            result.put("videos", out);
            return result.toString();
        } catch (Exception e) {
            Log.w(TAG, "the java video list is not readable", e);
            return empty();
        }
    }

    private static String httpGet(String url) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(6000);
            c.setReadTimeout(8000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("Cache-Control", "no-cache");
            int code = c.getResponseCode();
            if (code != 200) {
                Log.w(TAG, "the java video list returned " + code);
                return null;
            }
            InputStream in = c.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            in.close();
            return new String(out.toByteArray(), "UTF-8");
        } catch (Exception e) {
            Log.w(TAG, "cannot read the java video list", e);
            return null;
        } finally {
            if (c != null) {
                c.disconnect();
            }
        }
    }
}

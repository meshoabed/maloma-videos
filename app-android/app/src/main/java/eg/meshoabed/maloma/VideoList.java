package eg.meshoabed.maloma;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/**
 * ليستة فيديوهات على الموقع، واحدة لكل قسم (جافا، كونسل، جودوت، شروحات يوتيوب،
 * تركات برمجية، تركات Godot).
 * أي درس جديد يتضاف في الليستة بيظهر في التطبيق من غير تحديث.
 * مفيش أرقام هنا: العنوان والمدة بس.
 */
final class VideoList {

    private static final String TAG = "MalomaVideos";
    private static final String BASE = "https://meshoabed.github.io/maloma-videos/";
    static final String JAVA_URL = BASE + "java/videos.json";
    static final String CONSOLE_URL = BASE + "console/videos.json";
    static final String GODOT_URL = BASE + "godot/videos.json";
    static final String SHORTS_URL = BASE + "shorts/videos.json";
    static final String TRICKS_URL = BASE + "tricks/videos.json";
    static final String GODOT_TRICKS_URL = BASE + "godot-tricks/videos.json";

    private static final Map<String, String> CACHE = new HashMap<>();

    private VideoList() {
    }

    /** آخر ليستة معروفة للقسم ده، ولو مفيش بترجّع ليستة فاضية. */
    static String cachedJson(String url) {
        String json = CACHE.get(url);
        return json != null ? json : empty();
    }

    static String empty() {
        return "{\"videos\":[]}";
    }

    /** بتجيب ليستة القسم من الموقع. لازم تتنادى من ثريد مش الـ UI. */
    static String refresh(String url) {
        String body = httpGet(url);
        if (body == null) {
            return cachedJson(url);
        }
        String json = parse(body);
        if (!empty().equals(json)) {
            CACHE.put(url, json);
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
                    Log.w(TAG, "skipping an incomplete video entry");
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
            Log.w(TAG, "a video list is not readable", e);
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
                Log.w(TAG, "video list " + url + " returned " + code);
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
            Log.w(TAG, "cannot read " + url, e);
            return null;
        } finally {
            if (c != null) {
                c.disconnect();
            }
        }
    }
}

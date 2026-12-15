package eg.meshoabed.maloma;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * فيديوهات جافا: بنقراها من نفس ليستة المكتبة اللي الموقع بيستخدمها،
 * فأي فيديو جافا يتنشر يظهر في التطبيق من غير تحديث.
 * مفيش أرقام هنا: الليستة دي بتعرض العنوان والمدة بس.
 */
final class JavaVideos {

    private static final String TAG = "MalomaVideos";
    static final String LIBRARY_URL = "https://meshoabed.github.io/maloma-videos/index.html";

    private static final Pattern ARRAY =
            Pattern.compile("const VIDEOS\\s*=\\s*\\[(.*?)\\n\\];", Pattern.DOTALL);
    private static final Pattern JAVA_TAG = Pattern.compile("tag\\s*:\\s*'[^']*جافا[^']*'");
    private static final Pattern JAVA_DIR = Pattern.compile("dir\\s*:\\s*'[^']*java[^']*'");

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
        String html = httpGet(LIBRARY_URL);
        if (html == null) {
            return cachedJson();
        }
        String json = parseFromLibraryHtml(html);
        cached = json;
        return json;
    }

    /**
     * بتطلع فيديوهات جافا من صفحة المكتبة.
     * الفيديو يعتبر جافا لو الـ tag فيه «جافا» أو المجلد فيه «java».
     */
    static String parseFromLibraryHtml(String html) {
        JSONArray videos = new JSONArray();
        if (html == null) {
            return empty();
        }
        Matcher m = ARRAY.matcher(html);
        if (!m.find()) {
            Log.w(TAG, "the library list was not found in the page");
            return empty();
        }
        String[] lines = m.group(1).split("\n");
        for (String line : lines) {
            boolean isJava = JAVA_TAG.matcher(line).find() || JAVA_DIR.matcher(line).find();
            if (!isJava) {
                continue;
            }
            String dir = field(line, "dir");
            String file = field(line, "file");
            String title = field(line, "title");
            if (dir.isEmpty() || file.isEmpty() || title.isEmpty()) {
                continue;
            }
            try {
                JSONObject v = new JSONObject();
                v.put("title", title);
                v.put("dir", dir);
                v.put("file", file);
                v.put("poster", field(line, "poster"));
                v.put("duration", field(line, "duration"));
                videos.put(v);
            } catch (Exception e) {
                Log.w(TAG, "bad java video entry", e);
            }
        }
        JSONObject root = new JSONObject();
        try {
            root.put("videos", videos);
        } catch (Exception e) {
            return empty();
        }
        return root.toString();
    }

    private static String field(String line, String name) {
        Matcher m = Pattern.compile(name + "\\s*:\\s*'([^']*)'").matcher(line);
        return m.find() ? m.group(1) : "";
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
                Log.w(TAG, "library page returned " + code);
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
            Log.w(TAG, "cannot read the library page", e);
            return null;
        } finally {
            if (c != null) {
                c.disconnect();
            }
        }
    }
}

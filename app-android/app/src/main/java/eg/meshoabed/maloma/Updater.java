package eg.meshoabed.maloma;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * التحديث من جوه التطبيق: بنقرا ملف نسخة على الموقع، ولو فيه أحدث بننزّله
 * ونسلّمه لمسطّب أندرويد. مفيش ملف نص-نازل بيفضل ورانا، ولو الصلاحية مش ممنوحة
 * بنقول للمستخدم يفتحها من الإعدادات.
 */
final class Updater {

    private static final String TAG = "MalomaVideos";
    static final String VERSION_URL = "https://meshoabed.github.io/maloma-videos/app/version.json";
    static final String APK_NAME = "maloma-update.apk";

    static final class Info {
        final int code;
        final String name;
        final String apk;

        Info(int code, String name, String apk) {
            this.code = code;
            this.name = name;
            this.apk = apk;
        }
    }

    private Updater() {
    }

    /** أحدث من اللي عندنا؟ */
    static boolean isNewer(int current, int remote) {
        return remote > current;
    }

    /** بتقرا ملف النسخة. بترجّع null لو الملف مش موجود أو مش مفهوم. */
    static Info parse(String body) {
        if (body == null) {
            return null;
        }
        try {
            JSONObject o = new JSONObject(body);
            int code = o.optInt("versionCode", 0);
            String apk = o.optString("apk", "").trim();
            if (code <= 0 || apk.isEmpty()) {
                return null;
            }
            return new Info(code, o.optString("versionName", "").trim(), apk);
        } catch (Exception e) {
            Log.w(TAG, "the version file is not readable", e);
            return null;
        }
    }

    /** بترجّع أحدث نسخة معروفة على الموقع، أو null لو الشبكة وقعت. */
    static Info latest() {
        String body = httpGet(VERSION_URL);
        return parse(body);
    }

    /** هل أندرويد هيسمح لنا نفتح المسطّب؟ (أندرويد 8 وفوق) */
    static boolean canInstall(Context ctx) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return true;
        }
        return ctx.getPackageManager().canRequestPackageInstalls();
    }

    /** شاشة السماح بالتثبيت من التطبيق ده. */
    static void openInstallSettings(Context ctx) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        try {
            Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + ctx.getPackageName()));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception e) {
            Log.w(TAG, "cannot open the install permission screen", e);
        }
    }

    static File updatesDir(Context ctx) {
        File base = ctx.getExternalFilesDir(null);
        if (base == null) {
            base = ctx.getFilesDir();
        }
        File dir = new File(base, "updates");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        return dir;
    }

    /** بينضّف أي ملف ناقص أو قديم قبل ما نبدأ. */
    static void clean(Context ctx) {
        File dir = updatesDir(ctx);
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File f : files) {
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }
    }

    /**
     * بينزّل الـ APK في ملف .part وبس لما يخلص بينقله لاسمه النهائي،
     * فمفيش ملف نصفه نازل بيفضل على الموبايل.
     */
    static File download(Context ctx, String url) throws IOException {
        File dir = updatesDir(ctx);
        File part = new File(dir, APK_NAME + ".part");
        File target = new File(dir, APK_NAME);
        //noinspection ResultOfMethodCallIgnored
        part.delete();
        //noinspection ResultOfMethodCallIgnored
        target.delete();

        HttpURLConnection c = null;
        InputStream in = null;
        FileOutputStream out = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(20000);
            c.setInstanceFollowRedirects(true);
            int code = c.getResponseCode();
            if (code != 200) {
                throw new IOException("apk download returned " + code);
            }
            in = c.getInputStream();
            out = new FileOutputStream(part);
            byte[] buf = new byte[32768];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            out.flush();
            out.close();
            out = null;
            in.close();
            in = null;

            if (part.length() <= 0) {
                throw new IOException("the downloaded apk is empty");
            }
            if (!part.renameTo(target)) {
                throw new IOException("cannot move the apk into place");
            }
            return target;
        } finally {
            if (out != null) {
                try { out.close(); } catch (IOException ignored) { }
            }
            if (in != null) {
                try { in.close(); } catch (IOException ignored) { }
            }
            if (c != null) {
                c.disconnect();
            }
            if (part.exists()) {
                //noinspection ResultOfMethodCallIgnored
                part.delete();
            }
        }
    }

    /** بيسلّم الملف لمسطّب أندرويد. */
    static boolean install(Context ctx, File apk) {
        try {
            Uri uri = Uri.parse("content://" + ctx.getPackageName() + ".fileprovider/updates/" + apk.getName());
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
            return true;
        } catch (Exception e) {
            Log.w(TAG, "cannot open the installer", e);
            return false;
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
            if (c.getResponseCode() != 200) {
                return null;
            }
            InputStream in = c.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            in.close();
            return new String(out.toByteArray(), "UTF-8");
        } catch (Exception e) {
            Log.w(TAG, "cannot read the version file", e);
            return null;
        } finally {
            if (c != null) {
                c.disconnect();
            }
        }
    }
}

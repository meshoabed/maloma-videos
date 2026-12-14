package eg.meshoabed.maloma;

import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import java.io.File;

/**
 * الحاجات المشتركة بين التحميل والمشاركة، static عشان تتختبر من غير Activity.
 */
final class ShareKit {

    static final String SITE_BASE = "https://meshoabed.github.io/maloma-videos/";
    static final String SITE_ORIGIN = "https://meshoabed.github.io";

    private ShareKit() {
    }

    /**
     * الصفحة بتبعت مسار نسبي زي "083-webgl/webgl-save-1080x1920.mp4".
     * الـ DownloadManager والـ Intent محتاجين لينك كامل، فبنكمّله هنا.
     */
    static String absoluteUrl(String url) {
        if (url == null) {
            return null;
        }
        String u = url.trim();
        if (u.isEmpty()) {
            return null;
        }
        if (u.startsWith("//")) {
            return "https:" + u;
        }
        if (u.startsWith("/")) {
            return SITE_ORIGIN + u;
        }
        if (u.regionMatches(true, 0, "https://", 0, 8)) {
            return u;
        }
        if (u.matches("^[a-zA-Z][a-zA-Z0-9+.\\-]*:.*")) {
            // أي بروتوكول تاني (http، file، javascript، data) مرفوض
            return null;
        }
        return SITE_BASE + u;
    }

    /** اسم الملف بيتشال منه أي حرف مش مسموح في أسماء الملفات. */
    static String safeFileName(String raw) {
        String name = (raw == null) ? "" : raw.trim();
        name = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "");
        name = name.replaceAll("\\s+", " ").trim();
        if (name.isEmpty()) {
            name = "maloma-video";
        }
        if (name.length() > 80) {
            name = name.substring(0, 80).trim();
        }
        if (!name.toLowerCase().endsWith(".mp4")) {
            name = name + ".mp4";
        }
        return name;
    }

    /** الفولدر اللي بننزّل فيه نسخة المشاركة (جوه التطبيق، من غير أي صلاحية). */
    static File shareDir(Context ctx) {
        File base = ctx.getExternalFilesDir(null);
        if (base == null) {
            base = ctx.getCacheDir();
        }
        return new File(base, "share");
    }

    /** الملف المؤقت اللي بننزّل فيه قبل ما نغيّر اسمه للاسم النهائي. */
    static File partFileFor(File target) {
        return new File(target.getParentFile(), target.getName() + ".part");
    }

    static Uri shareUri(String packageName, String fileName) {
        return Uri.parse("content://" + packageName + ".fileprovider/share/" + Uri.encode(fileName));
    }

    /** intent المشاركة: الملف نفسه عن طريق content://، والعنوان والكابشن كنص. */
    static Intent buildShareIntent(Context ctx, File file, String title, String caption) {
        Uri uri = shareUri(ctx.getPackageName(), file.getName());
        String safeTitle = (title == null) ? "" : title;
        String text = (caption == null || caption.isEmpty()) ? safeTitle : safeTitle + "\n\n" + caption;

        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("video/mp4");
        send.putExtra(Intent.EXTRA_STREAM, uri);
        send.putExtra(Intent.EXTRA_TEXT, text);
        send.putExtra(Intent.EXTRA_TITLE, safeTitle);
        send.putExtra(Intent.EXTRA_SUBJECT, safeTitle);
        send.setClipData(ClipData.newRawUri(safeTitle, uri));
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return send;
    }
}

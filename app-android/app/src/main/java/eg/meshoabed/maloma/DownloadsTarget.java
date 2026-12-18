package eg.meshoabed.maloma;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * مكان الكتابة جوه مجلد التنزيلات.
 * أندرويد 10 وأعلى: MediaStore، فالملف بيظهر في تطبيق الملفات على طول.
 * أندرويد 9 وأقل: ملف مباشر في مجلد التنزيلات وبعده إبلاغ الماسح الضوئي.
 * الملف بياخد اسم جديد لو الاسم موجود بالفعل، والاسم النهائي هو اللي بيتقال للمستخدم.
 */
final class DownloadsTarget {

    private static final String TAG = "MalomaVideos";

    private final Context context;
    private final String wanted;
    private Uri item;
    private File part;
    private File target;
    private String name;

    DownloadsTarget(Context context, String wantedName) {
        this.context = context;
        this.wanted = wantedName;
        this.name = wantedName;
    }

    /** الاسم اللي الملف اتحفظ بيه فعلاً (ممكن يختلف لو الاسم كان موجود). */
    String name() {
        return name;
    }

    /** المكان اللي الملف بيتكتب فيه، بعد ما open() نجح. */
    Uri uri() {
        return item;
    }

    File file() {
        return target;
    }

    /**
     * بيفتح مكان الكتابة. من أندرويد 10 بنجرب مكتبة الفيديو الأول (عشان الفيديو يتفهرس
     * مع الفيديوهات)، ولو رفضت بنجرب مكتبة التنزيلات، ولو الاتنين رفضوا بنطلع السبب.
     * قبل أندرويد 10 بنكتب الملف مباشرة في مجلد التنزيلات.
     */
    OutputStream open() throws IOException {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentResolver resolver = context.getContentResolver();
            Uri[] collections = {
                    MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                    MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            };
            IOException refusal = null;
            for (Uri collection : collections) {
                try {
                    ContentValues values = Saver.videoValues(wanted);
                    item = resolver.insert(collection, values);
                    if (item == null) {
                        throw new Saver.StoreException("insert returned null for " + collection);
                    }
                    name = displayNameOf(resolver, item);
                    OutputStream out = resolver.openOutputStream(item, "w");
                    if (out == null) {
                        throw new Saver.StoreException("openOutputStream returned null for " + collection);
                    }
                    Log.i(TAG, "saving through " + collection);
                    return out;
                } catch (Exception e) {
                    Log.w(TAG, "MediaStore refused the file in " + collection, e);
                    if (item != null) {
                        try {
                            resolver.delete(item, null, null);
                        } catch (Exception ignored) {
                        }
                        item = null;
                    }
                    if (refusal == null) {
                        refusal = (e instanceof IOException)
                                ? (IOException) e
                                : new Saver.StoreException(collection + ": " + e);
                    }
                }
            }
            throw (refusal != null) ? refusal : new Saver.StoreException("no MediaStore collection accepted the file");
        }

        File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        if (dir == null) {
            throw new Saver.StoreException("Downloads directory unavailable");
        }
        if (!dir.exists() && !dir.mkdirs()) {
            throw new Saver.StoreException("cannot create " + dir);
        }
        target = freeFile(dir, wanted);
        name = target.getName();
        part = new File(dir, name + ".part");
        return new FileOutputStream(part);
    }

    /** الكتابة خلصت: الملف يظهر في الملفات، أو الملف المؤقت ياخد اسمه النهائي. */
    void finish() throws IOException {
        if (item != null) {
            context.getContentResolver().update(item, Saver.publishedValues(), null, null);
            return;
        }
        if (part == null || target == null) {
            throw new Saver.StoreException("nothing to finish");
        }
        if (!part.renameTo(target)) {
            throw new Saver.StoreException("rename failed: " + part);
        }
        MediaScannerConnection.scanFile(context, new String[]{target.getAbsolutePath()},
                new String[]{Saver.MIME_TYPE}, null);
    }

    /** فشل في النص: نشيل اللي اتكتب، عشان ما يسبش في التنزيلات ملف ناقص. */
    void abort() {
        if (item != null) {
            try {
                context.getContentResolver().delete(item, null, null);
            } catch (Exception e) {
                Log.w(TAG, "cannot delete half-written item " + item, e);
            }
            item = null;
        }
        if (part != null && part.exists() && !part.delete()) {
            Log.w(TAG, "cannot delete " + part);
        }
    }

    private static String displayNameOf(ContentResolver resolver, Uri uri) {
        Cursor cursor = null;
        try {
            cursor = resolver.query(uri, new String[]{MediaStore.MediaColumns.DISPLAY_NAME}, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                String shown = cursor.getString(0);
                if (shown != null && !shown.trim().isEmpty()) {
                    return shown;
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "cannot read display name for " + uri, e);
        } finally {
            if (cursor != null) cursor.close();
        }
        return uri.getLastPathSegment() == null ? "maloma-video.mp4" : uri.getLastPathSegment();
    }

    /** اسم فاضي في مجلد التنزيلات: الاسم الأصلي، وبعده " (2)" و" (3)". */
    static File freeFile(File dir, String name) {
        File candidate = new File(dir, name);
        if (!candidate.exists()) {
            return candidate;
        }
        String base = name;
        String ext = "";
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            base = name.substring(0, dot);
            ext = name.substring(dot);
        }
        for (int i = 2; i < 100; i++) {
            candidate = new File(dir, base + " (" + i + ")" + ext);
            if (!candidate.exists()) {
                return candidate;
            }
        }
        return new File(dir, base + " (" + System.currentTimeMillis() + ")" + ext);
    }
}

package eg.meshoabed.maloma;

import android.content.ContentValues;
import android.content.Context;
import android.provider.MediaStore;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import javax.net.ssl.SSLException;

/**
 * قواعد الحفظ في مجلد التنزيلات: الملف بيتكتب فين، والسبب الحقيقي لأي فشل
 * بيتحوّل لجملة قصيرة المستخدم يقدر يقراها ويقولها.
 * كل اللي هنا static عشان الاختبارات تشغّله على الـ JVM من غير موبايل.
 */
final class Saver {

    /** الفولدر اللي الفيديو بيتحفظ فيه جوه التنزيلات. */
    static final String RELATIVE_PATH = "Download/";
    static final String MIME_TYPE = "video/mp4";

    /** بيتنادى كل شوية وانت بتنزّل، عشان شريط التقدم. */
    interface Progress {
        void onProgress(long done, long total);
    }

    private Saver() {
    }

    /** قيم MediaStore للملف وهو لسه بيتكتب: الاسم، النوع، الفولدر، وعلامة "مش جاهز". */
    static ContentValues videoValues(String name) {
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        values.put(MediaStore.MediaColumns.MIME_TYPE, MIME_TYPE);
        values.put(MediaStore.MediaColumns.RELATIVE_PATH, RELATIVE_PATH);
        values.put(MediaStore.MediaColumns.IS_PENDING, 1);
        return values;
    }

    /** بعد ما البايتس تخلص: نشيل علامة "مش جاهز" عشان الملف يظهر في تطبيق الملفات. */
    static ContentValues publishedValues() {
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.IS_PENDING, 0);
        return values;
    }

    /** بينقل بايتس ملف موجود على الموبايل (مش من الشبكة) وبيرجّع اللي اتكتب. */
    static long copy(InputStream in, OutputStream out, long total, Progress progress) throws IOException {
        byte[] buffer = new byte[64 * 1024];
        long done = 0L;
        long lastPublish = 0L;
        int read;
        while ((read = in.read(buffer)) != -1) {
            if (read == 0) continue;
            out.write(buffer, 0, read);
            done += read;
            long now = System.currentTimeMillis();
            if (progress != null && now - lastPublish > 200) {
                lastPublish = now;
                progress.onProgress(done, total);
            }
        }
        out.flush();
        if (progress != null) {
            progress.onProgress(done, total);
        }
        return done;
    }

    /**
     * نفس النقل، بس للفيديو اللي جاي من السيرفر: بيتأكد إن اللي رجع فيديو فعلاً
     * (مش صفحة ويب) وإن الملف كامل، ولو لأ بيرمي سبب واضح بدل ما يحفظ حاجة مكسورة.
     */
    static long copyVideo(InputStream in, OutputStream out, long total, Progress progress) throws IOException {
        byte[] buffer = new byte[64 * 1024];
        int read = in.read(buffer);
        if (read < 0) {
            throw new SourceException(R.string.reason_empty_file, "the server sent no bytes");
        }
        if (read == 0 || !looksLikeVideo(buffer, read)) {
            throw new SourceException(R.string.reason_not_video, "not a video: " + startOf(buffer, read));
        }
        out.write(buffer, 0, read);
        long done = read;
        long lastPublish = 0L;
        while ((read = in.read(buffer)) != -1) {
            if (read == 0) continue;
            out.write(buffer, 0, read);
            done += read;
            long now = System.currentTimeMillis();
            if (progress != null && now - lastPublish > 200) {
                lastPublish = now;
                progress.onProgress(done, total);
            }
        }
        out.flush();
        if (progress != null) {
            progress.onProgress(done, total);
        }
        if (total > 0 && done != total) {
            throw new SourceException(R.string.reason_short_file, "short file",
                    humanSize(done), humanSize(total));
        }
        return done;
    }

    /** أول بايتس الفيديو: mp4 بيبدأ بصندوق ftyp، و webm/mkv بعلامة معروفة. */
    static boolean looksLikeVideo(byte[] head, int length) {
        if (length >= 8
                && head[4] == 'f' && head[5] == 't' && head[6] == 'y' && head[7] == 'p') {
            return true;
        }
        if (length >= 4
                && (head[0] & 0xFF) == 0x1A && (head[1] & 0xFF) == 0x45
                && (head[2] & 0xFF) == 0xDF && (head[3] & 0xFF) == 0xA3) {
            return true;
        }
        return length >= 12
                && head[0] == 'R' && head[1] == 'I' && head[2] == 'F' && head[3] == 'F';
    }

    private static String startOf(byte[] head, int length) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < Math.min(length, 12); i++) {
            char c = (char) (head[i] & 0xFF);
            text.append(c >= 32 && c < 127 ? c : '.');
        }
        return text.toString();
    }

    /** السبب الحقيقي للفشل بجملة عربي قصيرة، من نوع الاستثناء أو كود السيرفر. */
    static String reasonText(Context ctx, Throwable t) {
        if (t instanceof SourceException) {
            SourceException source = (SourceException) t;
            return ctx.getString(source.reasonRes, source.args);
        }
        if (t instanceof HttpStatusException) {
            int code = ((HttpStatusException) t).code;
            if (code == 404) return ctx.getString(R.string.reason_http_missing, code);
            if (code == 403) return ctx.getString(R.string.reason_http_refused, code);
            if (code == 429) return ctx.getString(R.string.reason_http_busy, code);
            if (code >= 500) return ctx.getString(R.string.reason_http_server, code);
            return ctx.getString(R.string.reason_http, code);
        }
        if (t instanceof UnknownHostException) {
            return ctx.getString(R.string.reason_no_net);
        }
        if (t instanceof SocketTimeoutException) {
            return ctx.getString(R.string.reason_timeout);
        }
        if (t instanceof NoRouteToHostException || t instanceof ConnectException) {
            return ctx.getString(R.string.reason_connect);
        }
        if (t instanceof SSLException) {
            return ctx.getString(R.string.reason_ssl);
        }
        if (t instanceof SecurityException) {
            return ctx.getString(R.string.reason_permission);
        }
        if (t instanceof StoreException) {
            return ctx.getString(R.string.reason_store);
        }
        if (t instanceof IOException) {
            String message = t.getMessage() == null ? "" : t.getMessage().toLowerCase();
            if (message.contains("enospc") || message.contains("no space")
                    || message.contains("space left") || message.contains("disk full")) {
                return ctx.getString(R.string.reason_no_space);
            }
        }
        return ctx.getString(R.string.reason_unknown);
    }

    /**
     * السطر اللي بيتعرض على الشاشة: «التحميل فشل: مفيش نت (UnknownHostException)».
     * نوع الاستثناء في الآخر عشان يتقال زي ما هو ويتعرف منه السبب بالظبط.
     */
    static String failLine(Context ctx, String action, Throwable t) {
        Throwable cause = (t == null) ? new IOException("unknown") : t;
        return ctx.getString(R.string.failed_reason, action, reasonText(ctx, cause))
                + " (" + cause.getClass().getSimpleName() + ")";
    }

    static String humanSize(long bytes) {
        if (bytes <= 0) return "0";
        if (bytes < 1024L * 1024L) return (bytes / 1024L) + " ك.ب";
        return String.format(java.util.Locale.US, "%.1f م.ب", bytes / (1024.0 * 1024.0));
    }

    /** السيرفر رد بكود مش 200. */
    static final class HttpStatusException extends IOException {
        final int code;

        HttpStatusException(int code) {
            super("HTTP " + code);
            this.code = code;
        }
    }

    /** اللي رجع من السيرفر مش فيديو كامل (صفحة ويب، ملف فاضي، أو ناقص). */
    static final class SourceException extends IOException {
        final int reasonRes;
        final Object[] args;

        SourceException(int reasonRes, String detail, Object... args) {
            super(detail);
            this.reasonRes = reasonRes;
            this.args = args;
        }
    }

    /** مكان الحفظ نفسه رفض: MediaStore أو مجلد التنزيلات. */
    static final class StoreException extends IOException {
        StoreException(String message) {
            super(message);
        }
    }
}

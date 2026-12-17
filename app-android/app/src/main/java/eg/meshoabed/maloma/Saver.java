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

    /** بينقل البايتس من الشبكة للملف، وبيرجّع عدد البايتس اللي اتكتبت. */
    static long copy(InputStream in, OutputStream out, long total, Progress progress) throws IOException {
        byte[] buffer = new byte[64 * 1024];
        long done = 0L;
        long lastPublish = 0L;
        int read;
        while ((read = in.read(buffer)) > 0) {
            out.write(buffer, 0, read);
            done += read;
            long now = System.currentTimeMillis();
            if (progress != null && (now - lastPublish > 200 || read < buffer.length)) {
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

    /** السبب الحقيقي للفشل بجملة عربي قصيرة، من نوع الاستثناء أو كود السيرفر. */
    static String reasonText(Context ctx, Throwable t) {
        if (t instanceof HttpStatusException) {
            return ctx.getString(R.string.reason_http, ((HttpStatusException) t).code);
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

    /** السيرفر رد بكود مش 200. */
    static final class HttpStatusException extends IOException {
        final int code;

        HttpStatusException(int code) {
            super("HTTP " + code);
            this.code = code;
        }
    }

    /** مكان الحفظ نفسه رفض: MediaStore أو مجلد التنزيلات. */
    static final class StoreException extends IOException {
        StoreException(String message) {
            super(message);
        }
    }
}

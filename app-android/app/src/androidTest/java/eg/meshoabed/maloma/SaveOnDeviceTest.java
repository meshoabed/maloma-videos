package eg.meshoabed.maloma;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Random;

/**
 * بيتشغّل على موبايل/إيميوليتور أندرويد حقيقي (مش JVM):
 * بينزّل بايتس من سيرفر محلي ويكتبها في مجلد التنزيلات عن طريق MediaStore،
 * وبعدين يقرأ الملف تاني من التنزيلات ويتأكد إن البايتس هي هي.
 */
@RunWith(AndroidJUnit4.class)
public class SaveOnDeviceTest {

    private static final String NAME = "maloma-save-test.mp4";

    @Test
    public void downloadSavesTheVideoIntoTheDownloadsFolder() throws Exception {
        Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();
        byte[] payload = new byte[200_000];
        new Random(3).nextBytes(payload);

        ServerSocket server = serveOnce(200, payload);
        try {
            String url = "http://127.0.0.1:" + server.getLocalPort() + "/v.mp4";
            HttpURLConnection conn = MainActivity.openConnection(url);

            DownloadsTarget dest = new DownloadsTarget(ctx, NAME);
            OutputStream out = dest.open();
            long bytes = Saver.copy(conn.getInputStream(), out, conn.getContentLengthLong(), null);
            out.close();
            dest.finish();

            assertEquals("عدد البايتس اللي اتكتبت", payload.length, bytes);
            Uri item = dest.uri();
            assertNotNull("MediaStore ما رجّعش مكان للملف", item);

            Cursor cursor = ctx.getContentResolver().query(item, new String[]{
                    MediaStore.MediaColumns.DISPLAY_NAME,
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    MediaStore.MediaColumns.IS_PENDING,
                    MediaStore.MediaColumns.SIZE}, null, null, null);
            assertNotNull("مش قادر أقرأ صف الملف من MediaStore", cursor);
            assertTrue("صف الملف مش موجود", cursor.moveToFirst());
            assertEquals(NAME, cursor.getString(0));
            String relative = cursor.getString(1);
            assertTrue("الفولدر: " + relative,
                    relative != null && relative.toLowerCase().startsWith("download"));
            assertEquals("الملف لسه معلّم إنه بيتكتب", 0, cursor.getInt(2));
            assertEquals("الحجم المسجل", payload.length, cursor.getInt(3));
            cursor.close();

            InputStream in = ctx.getContentResolver().openInputStream(item);
            assertNotNull(in);
            ByteArrayOutputStream read = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) > 0) {
                read.write(buffer, 0, n);
            }
            in.close();
            assertArrayEquals("البايتس اللي في التنزيلات مش هي اللي نزلت", payload, read.toByteArray());

            ctx.getContentResolver().delete(item, null, null);
        } finally {
            server.close();
        }
    }

    /** سيرفر HTTP صغير جوه الاختبار: طلب واحد ورد واحد. */
    private static ServerSocket serveOnce(final int status, final byte[] payload) throws IOException {
        final ServerSocket server = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
        Thread thread = new Thread(() -> {
            try (Socket socket = server.accept()) {
                InputStream in = socket.getInputStream();
                StringBuilder head = new StringBuilder();
                int c;
                while ((c = in.read()) != -1) {
                    head.append((char) c);
                    if (head.length() >= 4 && head.substring(head.length() - 4).equals("\r\n\r\n")) break;
                }
                OutputStream out = socket.getOutputStream();
                String headers = "HTTP/1.1 " + status + " OK\r\n"
                        + "Content-Type: video/mp4\r\n"
                        + "Content-Length: " + payload.length + "\r\n"
                        + "Connection: close\r\n\r\n";
                out.write(headers.getBytes(StandardCharsets.US_ASCII));
                out.write(payload);
                out.flush();
            } catch (IOException ignored) {
            }
        }, "device-test-http");
        thread.setDaemon(true);
        thread.start();
        return server;
    }
}

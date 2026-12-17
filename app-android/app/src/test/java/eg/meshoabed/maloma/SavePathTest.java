package eg.meshoabed.maloma;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.ContentValues;
import android.content.Context;
import android.provider.MediaStore;

import com.sun.net.httpserver.HttpServer;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * بيختبر سكة الحفظ نفسها: الملف بيروح فين، البايتس بتوصل كاملة،
 * وأي فشل بيطلع بجملة بتقول السبب الحقيقي.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SavePathTest {

    private Context ctx() {
        return RuntimeEnvironment.getApplication();
    }

    // ------------------------------------------------------------ مكان الحفظ

    @Test
    public void downloadValuesPointAtTheDownloadsFolder() {
        ContentValues values = Saver.videoValues("ليه-الصورة-بتختفي.mp4");
        assertEquals("ليه-الصورة-بتختفي.mp4", values.getAsString(MediaStore.MediaColumns.DISPLAY_NAME));
        assertEquals("video/mp4", values.getAsString(MediaStore.MediaColumns.MIME_TYPE));
        assertEquals("Download/", values.getAsString(MediaStore.MediaColumns.RELATIVE_PATH));
        assertEquals(Integer.valueOf(1), values.getAsInteger(MediaStore.MediaColumns.IS_PENDING));
    }

    @Test
    public void publishingClearsThePendingFlag() {
        ContentValues values = Saver.publishedValues();
        assertEquals(Integer.valueOf(0), values.getAsInteger(MediaStore.MediaColumns.IS_PENDING));
        assertEquals(1, values.size());
    }

    @Test
    @Config(sdk = 28)
    public void oldAndroidWritesTheWholeFileIntoDownloads() throws IOException {
        DownloadsTarget dest = new DownloadsTarget(ctx(), "منتج رقم 8.mp4");
        byte[] data = "0123456789abcdef".getBytes(StandardCharsets.UTF_8);
        OutputStream out = dest.open();
        out.write(data);
        out.close();
        dest.finish();

        File saved = dest.file();
        assertNotNull(saved);
        assertTrue("الملف مش موجود: " + saved, saved.exists());
        assertArrayEquals(data, Files.readAllBytes(saved.toPath()));
        assertEquals("منتج رقم 8.mp4", dest.name());
        assertTrue(saved.getParentFile().getName().equalsIgnoreCase("download")
                || saved.getParentFile().getName().equalsIgnoreCase("downloads"));
    }

    @Test
    public void anExistingNameGetsANewOneInsteadOfOverwriting() throws IOException {
        File dir = Files.createTempDirectory("downloads").toFile();
        File first = new File(dir, "clip.mp4");
        assertTrue(first.createNewFile());
        assertEquals("clip (2).mp4", DownloadsTarget.freeFile(dir, "clip.mp4").getName());
        assertTrue(new File(dir, "clip (2).mp4").createNewFile());
        assertEquals("clip (3).mp4", DownloadsTarget.freeFile(dir, "clip.mp4").getName());
    }

    // ------------------------------------------------------------ البايتس

    @Test
    public void copyMovesEveryByteAndReportsProgress() throws Exception {
        byte[] payload = new byte[300_000];
        new Random(7).nextBytes(payload);
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v.mp4", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "video/mp4");
            exchange.sendResponseHeaders(200, payload.length);
            exchange.getResponseBody().write(payload);
            exchange.close();
        });
        server.start();
        try {
            URL url = new URL("http://127.0.0.1:" + server.getAddress().getPort() + "/v.mp4");
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            long total = conn.getContentLengthLong();
            assertEquals(payload.length, total);

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            final AtomicInteger calls = new AtomicInteger();
            long bytes = Saver.copy(conn.getInputStream(), out, total, (done, all) -> calls.incrementAndGet());

            assertEquals(payload.length, bytes);
            assertArrayEquals(payload, out.toByteArray());
            assertTrue("التقدم ما اتناداش", calls.get() > 0);
        } finally {
            server.stop(0);
        }
    }

    // ------------------------------------------------------------ سبب الفشل

    @Test
    public void everyFailureKindGetsItsOwnSentence() {
        Context c = ctx();
        assertEquals(c.getString(R.string.reason_no_net),
                Saver.reasonText(c, new UnknownHostException("meshoabed.github.io")));
        assertEquals(c.getString(R.string.reason_timeout),
                Saver.reasonText(c, new SocketTimeoutException("timeout")));
        assertEquals(c.getString(R.string.reason_http, 404),
                Saver.reasonText(c, new Saver.HttpStatusException(404)));
        assertEquals(c.getString(R.string.reason_store),
                Saver.reasonText(c, new Saver.StoreException("insert returned null")));
        assertEquals(c.getString(R.string.reason_no_space),
                Saver.reasonText(c, new IOException("write failed: ENOSPC")));
        assertEquals(c.getString(R.string.reason_permission),
                Saver.reasonText(c, new SecurityException("denied")));
        assertEquals(c.getString(R.string.reason_unknown),
                Saver.reasonText(c, new IllegalStateException("?!")));
    }

    @Test
    public void theFailureLineSaysWhatFailedAndWhy() {
        Context c = ctx();
        String line = Saver.failLine(c, c.getString(R.string.action_download),
                new Saver.HttpStatusException(503));
        assertTrue(line, line.startsWith(c.getString(R.string.action_download)));
        assertTrue(line, line.contains("503"));
        assertTrue(line, line.contains("HttpStatusException"));

        String share = Saver.failLine(c, c.getString(R.string.action_share),
                new UnknownHostException("x"));
        assertTrue(share, share.contains(c.getString(R.string.reason_no_net)));
        assertTrue(share, share.contains("UnknownHostException"));
    }
}

package eg.meshoabed.maloma;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ProviderInfo;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * بيختبر الحاجات اللي بتكسر المشاركة والتحميل على الموبايل:
 * اللينك النسبي اللي جاي من الصفحة، الـ content:// URI، وإن البروفايدر بيقدّم نفس البايتس.
 */
// بيشتغل على JVM بنسخة أندرويد حقيقية (Robolectric)، مش على الموبايل
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ShareKitTest {

    private static final String ASSET = "083-webgl-save/webgl-save-1080x1920.mp4";

    @Test
    public void relativeUrlFromThePageBecomesAbsolute() {
        assertEquals("https://meshoabed.github.io/maloma-videos/" + ASSET, ShareKit.absoluteUrl(ASSET));
    }

    @Test
    public void rootRelativeAndProtocolRelativeUrlsAreAccepted() {
        assertEquals("https://meshoabed.github.io/maloma-videos/001-opener/opener-1080x1920.mp4",
                ShareKit.absoluteUrl("/maloma-videos/001-opener/opener-1080x1920.mp4"));
        assertEquals("https://cdn.example.com/a.mp4", ShareKit.absoluteUrl("//cdn.example.com/a.mp4"));
        assertEquals("https://example.com/a.mp4", ShareKit.absoluteUrl("https://example.com/a.mp4"));
    }

    @Test
    public void otherProtocolsAndEmptyValuesAreRejected() {
        assertNull(ShareKit.absoluteUrl(null));
        assertNull(ShareKit.absoluteUrl("   "));
        assertNull(ShareKit.absoluteUrl("http://meshoabed.github.io/maloma-videos/a.mp4"));
        assertNull(ShareKit.absoluteUrl("file:///data/local/tmp/a.mp4"));
        assertNull(ShareKit.absoluteUrl("javascript:alert(1)"));
        assertNull(ShareKit.absoluteUrl("data:video/mp4;base64,AAAA"));
    }

    @Test
    public void fileNameDropsIllegalCharactersAndKeepsTheTitle() {
        assertEquals("083-ليه-اللعبة-بتحفظ.mp4", ShareKit.safeFileName("083-ليه-اللعبة-بتحفظ.mp4"));
        assertEquals("abc.mp4", ShareKit.safeFileName("a/b:c*.mp4"));
        assertEquals("maloma-video.mp4", ShareKit.safeFileName("   "));
        assertTrue(ShareKit.safeFileName("clip").endsWith(".mp4"));
    }

    @Test
    public void shareIntentCarriesTheVideoAsContentUriAndTheCaption() throws IOException {
        Context ctx = RuntimeEnvironment.getApplication();
        File file = new File(ShareKit.shareDir(ctx), "083-عنوان.mp4");
        writeFile(file, new byte[]{1, 2, 3, 4});

        Intent intent = ShareKit.buildShareIntent(ctx, file, "العنوان", "#برمجة #أندرويد");

        assertEquals(Intent.ACTION_SEND, intent.getAction());
        assertEquals("video/mp4", intent.getType());
        assertTrue((intent.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0);

        Uri stream = intent.getParcelableExtra(Intent.EXTRA_STREAM);
        assertNotNull(stream);
        assertEquals("content", stream.getScheme());
        assertEquals(ctx.getPackageName() + ".fileprovider", stream.getAuthority());
        assertFalse(stream.toString().startsWith("file:"));

        assertNotNull(intent.getClipData());
        assertEquals(1, intent.getClipData().getItemCount());
        assertEquals(stream, intent.getClipData().getItemAt(0).getUri());

        assertEquals("العنوان\n\n#برمجة #أندرويد", intent.getStringExtra(Intent.EXTRA_TEXT));
    }

    @Test
    public void providerServesTheExactFileBytes() throws IOException {
        Context ctx = RuntimeEnvironment.getApplication();
        File file = new File(ShareKit.shareDir(ctx), "083-عنوان.mp4");
        byte[] payload = new byte[]{9, 8, 7, 6, 5, 4, 3, 2, 1};
        writeFile(file, payload);

        ShareFileProvider provider = provider(ctx);
        Uri uri = ShareKit.shareUri(ctx.getPackageName(), file.getName());

        assertEquals("video/mp4", provider.getType(uri));
        assertNotNull(provider.query(uri, null, null, null, null));

        ParcelFileDescriptor fd = provider.openFile(uri, "r");
        assertNotNull(fd);
        byte[] read = readAll(fd);
        fd.close();
        assertArrayEquals(payload, read);
    }

    @Test
    public void providerRefusesPathsOutsideItsFolder() throws IOException {
        Context ctx = RuntimeEnvironment.getApplication();
        ShareFileProvider provider = provider(ctx);
        Uri bad = Uri.parse("content://" + ctx.getPackageName()
                + ".fileprovider/share/..%2F..%2Fdatabases%2Fsecret.db");
        try {
            provider.openFile(bad, "r").close();
            fail("traversal must be refused");
        } catch (IllegalArgumentException expected) {
            // تمام
        } catch (IOException alsoFine) {
            // مفيش ملف برضه مرفوض
        }
    }

    @Test
    public void partFileSitsNextToTheTarget() {
        File target = new File("/tmp/share/083-عنوان.mp4");
        assertEquals("083-عنوان.mp4.part", ShareKit.partFileFor(target).getName());
        assertEquals("/tmp/share", ShareKit.partFileFor(target).getParent());
    }

    @Test
    public void aFinishedPartFileBecomesTheShareableFile() throws IOException {
        Context ctx = RuntimeEnvironment.getApplication();
        File target = new File(ShareKit.shareDir(ctx), "083-part.mp4");
        File part = ShareKit.partFileFor(target);
        writeFile(part, new byte[]{4, 5, 6});
        assertTrue(part.exists());
        if (target.exists()) {
            assertTrue(target.delete());
        }
        assertTrue(part.renameTo(target));
        assertFalse(part.exists());
        assertArrayEquals(new byte[]{4, 5, 6}, readAll(target));
    }

    private ShareFileProvider provider(Context ctx) {
        ShareFileProvider provider = new ShareFileProvider();
        ProviderInfo info = new ProviderInfo();
        info.authority = ctx.getPackageName() + ".fileprovider";
        provider.attachInfo(ctx, info);
        return provider;
    }

    private static void writeFile(File file, byte[] bytes) throws IOException {
        File dir = file.getParentFile();
        if (dir != null && !dir.exists()) {
            assertTrue(dir.mkdirs());
        }
        FileOutputStream out = new FileOutputStream(file);
        try {
            out.write(bytes);
        } finally {
            out.close();
        }
    }

    private static byte[] readAll(File file) throws IOException {
        FileInputStream in = new FileInputStream(file);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
        }
        in.close();
        return out.toByteArray();
    }

    private static byte[] readAll(ParcelFileDescriptor fd) throws IOException {
        FileInputStream in = new FileInputStream(fd.getFileDescriptor());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
        }
        in.close();
        return out.toByteArray();
    }
}

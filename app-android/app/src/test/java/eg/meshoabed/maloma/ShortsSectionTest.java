package eg.meshoabed.maloma;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/**
 * قسم شروحات يوتيوب: بيقرا ليسته من shorts/videos.json، كل فيديو بيتحمل من التاب
 * بنفس زرار التحميل اللي في باقي التطبيق، ومفيش فيديوهات مزروعة جوه الصفحة.
 */
@RunWith(RobolectricTestRunner.class)
public class ShortsSectionTest {

    @Test
    public void theSectionReadsItsListFromTheSite() throws Exception {
        String page = asset("shorts.html");
        assertTrue("the shorts page should render a video list", page.contains("renderVideos"));
        assertTrue("the shorts page needs a friendly empty state",
                page.contains("فيديوهات يوتيوب لسه هتنزل"));
        assertTrue("the shorts page talks to the app on its own hook",
                page.contains("MalomaApp.shortsOpen"));
        assertTrue("the list lives in shorts/videos.json",
                VideoList.SHORTS_URL.endsWith("/shorts/videos.json"));
    }

    /** التحميل بيمر على نفس جسر التطبيق اللي بيحفظ في مجلد Download. */
    @Test
    public void everyVideoHasTheAppDownloadButton() throws Exception {
        String page = asset("shorts.html");
        assertTrue("the download button must call the app bridge",
                page.contains("window.MalomaApp.download("));
        assertTrue("the card still offers a plain download link for the browser",
                page.contains("download=\""));
    }

    /** اللينك بيتكوّن تحت shorts/، مش في جذر الموقع (ده اللي كسر التحميل مرة). */
    @Test
    public void theFileLinkSitsUnderTheShortsFolder() throws Exception {
        String page = asset("shorts.html");
        assertTrue("the page must build its links under shorts/",
                page.contains("BASE + 'shorts/'"));
        assertTrue("the file link must use that folder", page.contains("DIR_BASE + v.dir"));
        assertTrue("the poster link must use that folder", page.contains("DIR_BASE + v.dir + '/' + v.poster"));
    }

    /** التاب ده مش نسخة من تاب جودوت ولا الكونسل. */
    @Test
    public void theShortsPageIsItsOwnPage() throws Exception {
        String page = asset("shorts.html");
        assertFalse("the shorts page still talks to the godot hook", page.contains("godotOpen"));
        assertFalse("the shorts page still talks to the console hook", page.contains("consoleOpen"));
        assertFalse("the shorts page must not carry lessons of its own", page.contains("الدرس"));
    }

    private String asset(String name) throws Exception {
        Context ctx = RuntimeEnvironment.getApplication();
        InputStream in = ctx.getAssets().open(name);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
        }
        in.close();
        return new String(out.toByteArray(), "UTF-8");
    }
}

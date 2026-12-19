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
 * قسم تركات برمجية: بيقرا ليسته من tricks/videos.json، كل تركة بتتحمل من التاب
 * بنفس زرار التحميل اللي في باقي التطبيق، ومفيش فيديوهات مزروعة جوه الصفحة.
 */
@RunWith(RobolectricTestRunner.class)
public class TricksSectionTest {

    @Test
    public void theSectionReadsItsListFromTheSite() throws Exception {
        String page = asset("tricks.html");
        assertTrue("the tricks page should render a video list", page.contains("renderVideos"));
        assertTrue("the tricks page needs a friendly empty state",
                page.contains("تركات برمجية لسه هتنزل"));
        assertTrue("the tricks page talks to the app on its own hook",
                page.contains("MalomaApp.tricksOpen"));
        assertTrue("the list lives in tricks/videos.json",
                VideoList.TRICKS_URL.endsWith("/tricks/videos.json"));
    }

    /** التحميل بيمر على نفس جسر التطبيق اللي بيحفظ في مجلد التنزيلات. */
    @Test
    public void everyTrickHasTheAppDownloadButton() throws Exception {
        String page = asset("tricks.html");
        assertTrue("the download button must call the app bridge",
                page.contains("window.MalomaApp.download("));
        assertTrue("the card still offers a plain download link for the browser",
                page.contains("download=\""));
    }

    /** اللينك بيتكوّن تحت tricks/، مش في جذر الموقع ولا تحت shorts/. */
    @Test
    public void theFileLinkSitsUnderTheTricksFolder() throws Exception {
        String page = asset("tricks.html");
        assertTrue("the page must build its links under tricks/",
                page.contains("BASE + 'tricks/'"));
        assertTrue("the file link must use that folder", page.contains("DIR_BASE + v.dir"));
        assertTrue("the poster link must use that folder",
                page.contains("DIR_BASE + v.dir + '/' + v.poster"));
    }

    /** التاب ده مش نسخة من تاب يوتيوب ولا جودوت ولا الكونسل. */
    @Test
    public void theTricksPageIsItsOwnPage() throws Exception {
        String page = asset("tricks.html");
        assertFalse("the tricks page still talks to the shorts hook", page.contains("shortsOpen"));
        assertFalse("the tricks page still points under shorts/", page.contains("'shorts/'"));
        assertFalse("the tricks page still talks to the godot hook", page.contains("godotOpen"));
        assertFalse("the tricks page still talks to the console hook", page.contains("consoleOpen"));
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

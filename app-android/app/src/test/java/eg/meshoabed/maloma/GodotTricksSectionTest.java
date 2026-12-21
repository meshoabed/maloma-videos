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
 * تاب تركات Godot: بيقرا ليسته من godot-tricks/videos.json، كل تركة بتتحمل وتتشارك
 * من نفس جسر التطبيق اللي في باقي التابات، والسحب لتحت بيطلب من التطبيق يقرا الليستة تاني.
 */
@RunWith(RobolectricTestRunner.class)
public class GodotTricksSectionTest {

    @Test
    public void theSectionReadsItsListFromTheSite() throws Exception {
        String page = asset("godot-tricks.html");
        assertTrue("the page should render a video list", page.contains("renderVideos"));
        assertTrue("the page needs a friendly empty state",
                page.contains("تركات جودوت لسه هتنزل"));
        assertTrue("the page talks to the app on its own hook",
                page.contains("MalomaApp.godotTricksOpen"));
        assertTrue("the list lives in godot-tricks/videos.json",
                VideoList.GODOT_TRICKS_URL.endsWith("/godot-tricks/videos.json"));
    }

    @Test
    public void everyCardHasDownloadAndShare() throws Exception {
        String page = asset("godot-tricks.html");
        assertTrue("the download button must call the app bridge",
                page.contains("window.MalomaApp.download("));
        assertTrue("the share button must call the app bridge",
                page.contains("window.MalomaApp.share("));
        assertTrue("the card still offers a plain download link for the browser",
                page.contains("download=\""));
    }

    @Test
    public void pullingDownAsksTheAppForAFreshList() throws Exception {
        String page = asset("godot-tricks.html");
        assertTrue("pull to refresh needs the app refresh hook",
                page.contains("MalomaApp.godotTricksRefresh"));
        assertTrue("the pull gesture listens for a touch", page.contains("touchstart"));
        assertTrue("the pull gesture shows it is refreshing", page.contains("بيتحدّث"));
    }

    @Test
    public void theFileLinkSitsUnderTheGodotTricksFolder() throws Exception {
        String page = asset("godot-tricks.html");
        assertTrue("the page must build its links under godot-tricks/",
                page.contains("BASE + 'godot-tricks/'"));
        assertTrue("the file link must use that folder", page.contains("DIR_BASE + v.dir"));
        assertTrue("the poster link must use that folder",
                page.contains("DIR_BASE + v.dir + '/' + v.poster"));
    }

    @Test
    public void thePageIsItsOwnPage() throws Exception {
        String page = asset("godot-tricks.html");
        assertFalse("it still talks to the tricks hook", page.contains("MalomaApp.tricksOpen"));
        assertFalse("it still talks to the shorts hook", page.contains("MalomaApp.shortsOpen"));
        assertFalse("it still talks to the course godot hook", page.contains("MalomaApp.godotOpen"));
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

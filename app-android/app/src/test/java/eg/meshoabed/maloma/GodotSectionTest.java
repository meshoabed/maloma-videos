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
 * قسم جودوت: بيبدأ فاضي بحالة واضحة، ومفيش دروس مخترعة جواه.
 * أول ما الدروس تنزل في godot/videos.json هتظهر لوحدها.
 */
@RunWith(RobolectricTestRunner.class)
public class GodotSectionTest {

    @Test
    public void theSectionPageStartsWithACleanEmptyState() throws Exception {
        String page = asset("godot.html");
        assertTrue("the godot page should render a video list", page.contains("renderVideos"));
        assertTrue("the godot page needs a friendly empty state",
                page.contains("دروس جودوت لسه هتنزل"));
        assertFalse("no lesson numbering in the godot page", page.contains("الدرس "));
        assertFalse("the godot page must not carry lessons of its own", page.contains("كورس"));
        assertTrue("the godot page talks to the app on its own hook",
                page.contains("MalomaApp.godotOpen"));
    }

    /** التاب ده مش نسخة من تاب الكونسل: مفيش فيه كلام الكونسل ولا الكونسل بتاعه. */
    @Test
    public void theGodotPageIsNotTheConsolePage() throws Exception {
        String page = asset("godot.html");
        assertFalse("the godot page still talks to the console hook", page.contains("consoleOpen"));
        assertFalse("the godot page still says الكونسل", page.contains("الكونسل"));
        assertFalse("the godot page still carries the Console name", page.contains("Console"));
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

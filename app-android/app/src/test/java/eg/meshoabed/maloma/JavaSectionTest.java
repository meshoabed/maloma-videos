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
import java.util.Arrays;
import java.util.List;

/**
 * قسم شروحات جافا فيه الفيديوهات بس.
 * الكورس المكتوب اتشال، والتست ده بيفشل لو رجع تاني بأي شكل.
 */
@RunWith(RobolectricTestRunner.class)
public class JavaSectionTest {

    @Test
    public void noWrittenCourseIsBundled() throws Exception {
        Context ctx = RuntimeEnvironment.getApplication();
        List<String> assets = Arrays.asList(ctx.getAssets().list(""));
        assertFalse("the written course data came back", assets.contains("java-course.json"));
        assertFalse("a lessons asset came back", assets.contains("lessons.json"));
    }

    @Test
    public void theSectionPageIsVideosOnly() throws Exception {
        String page = asset("java.html");
        assertFalse("the course renderer came back", page.contains("renderJavaCourse"));
        assertFalse("a course list came back", page.contains("كورس جافا"));
        assertFalse("a lesson detail screen came back", page.contains("dbody"));
        assertFalse("a lesson number line came back", page.contains("الدرس "));
        assertTrue("the page should still render the videos", page.contains("renderVideos"));
    }

    @Test
    public void theConsoleTabStartsWithACleanEmptyState() throws Exception {
        String page = asset("console.html");
        assertTrue("the console page should render a video list", page.contains("renderVideos"));
        assertTrue("the console page needs a friendly empty state",
                page.contains("دروس الكونسل لسه هتنزل"));
        assertFalse("the console page must not carry lessons of its own", page.contains("كورس"));
        assertFalse("no lesson numbering in the console page", page.contains("الدرس "));
        assertTrue("the console page talks to the app on its own hook",
                page.contains("MalomaApp.consoleOpen"));
        assertFalse("the page still carries the old Console name", page.contains("Console"));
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

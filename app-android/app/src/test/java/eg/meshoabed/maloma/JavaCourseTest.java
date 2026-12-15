package eg.meshoabed.maloma;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

/**
 * كورس جافا المختصر بيتحمّل من assets/java-course.json بنفس الكود اللي الشاشة بتستخدمه.
 * وبيتأكد إنه مختصر فعلاً: مفيش شرح طويل، ومفيش بلوكات كود.
 */
@RunWith(RobolectricTestRunner.class)
public class JavaCourseTest {

    private JSONArray lessons() throws Exception {
        Context ctx = RuntimeEnvironment.getApplication();
        String json = JavaCourse.rawJson(ctx);
        assertFalse("the java course asset did not load", json.contains("\"lessons\":[]"));
        return new JSONObject(json).getJSONArray("lessons");
    }

    @Test
    public void courseLoadsWithTwelveLessons() throws Exception {
        assertEquals(12, lessons().length());
    }

    @Test
    public void noLessonCarriesANumber() throws Exception {
        JSONArray lessons = lessons();
        for (int i = 0; i < lessons.length(); i++) {
            JSONObject lesson = lessons.getJSONObject(i);
            String title = lesson.optString("title");
            assertFalse("a lesson number field came back", lesson.has("n"));
            assertFalse("a title starts with a number: " + title, title.matches("^[0-9٠-٩].*"));
            assertFalse("a title carries a lesson prefix: " + title, title.contains("الدرس"));
        }
    }

    @Test
    public void theScreenShowsNoNumberBadgeOrLessonPrefix() throws Exception {
        String page = asset("java.html");
        assertFalse("the number badge came back into the page", page.contains("class=\"num\""));
        assertFalse("a lesson number line came back into the page", page.contains("dnum"));
        assertFalse("the page prints a lesson number prefix again", page.contains("الدرس "));
        assertFalse("the page reads a lesson number field again", page.contains("l.n"));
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

    @Test
    public void everyLessonIsShortAndHasNoCodeBlock() throws Exception {
        JSONArray lessons = lessons();
        for (int i = 0; i < lessons.length(); i++) {
            JSONObject lesson = lessons.getJSONObject(i);
            String where = "lesson " + lesson.optString("n");

            assertFalse(where + " has no title", lesson.optString("title").isEmpty());
            String body = lesson.optString("body");
            assertFalse(where + " has no text", body.isEmpty());
            assertTrue(where + " is too long to read in a minute: " + body.split("\\s+").length + " words",
                    body.split("\\s+").length <= 120);
            assertFalse(where + " still carries a code block", lesson.has("code"));
        }
    }
}

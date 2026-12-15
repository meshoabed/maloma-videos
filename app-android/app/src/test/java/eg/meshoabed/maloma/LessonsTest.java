package eg.meshoabed.maloma;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

/**
 * الدروس بتتحمّل من assets/lessons.json بنفس الكود اللي الشاشة بتستخدمه.
 * لو الملف باظ أو الـ JSON بقى غلط، التست ده يفشل والبناء يقف، مش التطبيق على الموبايل.
 */
@RunWith(RobolectricTestRunner.class)
public class LessonsTest {

    @Test
    public void lessonsAssetLoadsAndParses() throws Exception {
        Context ctx = RuntimeEnvironment.getApplication();

        String json = Lesson.rawJson(ctx);
        assertNotNull(json);
        assertFalse("the lessons asset did not load, Lesson fell back to the empty list",
                json.contains("\"lessons\":[]"));

        JSONObject root = new JSONObject(json);
        JSONArray lessons = root.getJSONArray("lessons");
        assertEquals(12, lessons.length());
    }

    @Test
    public void everyLessonHasATitleIntroAndLineByLineCode() throws Exception {
        JSONObject root = new JSONObject(Lesson.rawJson(RuntimeEnvironment.getApplication()));
        JSONArray lessons = root.getJSONArray("lessons");

        for (int i = 0; i < lessons.length(); i++) {
            JSONObject lesson = lessons.getJSONObject(i);
            String where = "lesson " + lesson.optString("n");

            assertFalse(where + " has no number", lesson.optString("n").isEmpty());
            assertFalse(where + " has no title", lesson.optString("title").isEmpty());
            assertFalse(where + " has no intro", lesson.optString("intro").isEmpty());

            JSONArray lines = lesson.getJSONArray("lines");
            assertTrue(where + " has no code lines", lines.length() > 0);
            for (int j = 0; j < lines.length(); j++) {
                JSONObject line = lines.getJSONObject(j);
                assertTrue(where + " line " + j + " has no code", line.has("c"));
                assertTrue(where + " line " + j + " has no explanation", line.has("w"));
            }
        }
    }
}

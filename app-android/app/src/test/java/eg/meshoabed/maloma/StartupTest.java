package eg.meshoabed.maloma;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.view.View;
import android.webkit.WebView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;

/**
 * التطبيق بيفتح من غير ما يقع، وبيفتح على الدروس.
 * 1.6 كان بيقع أول ما يفتح، والتست ده هو اللي كان لازم يمسكه.
 */
@RunWith(RobolectricTestRunner.class)
public class StartupTest {

    @Test
    public void activityStartsOnTheLessonsTab() {
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertNotNull(activity);

        WebView lessons = activity.findViewById(R.id.web_lessons);
        WebView videos = activity.findViewById(R.id.web);
        assertNotNull(lessons);
        assertNotNull(videos);
        assertEquals("the app should open on the lessons tab", View.VISIBLE, lessons.getVisibility());
        assertEquals("the videos tab should start hidden", View.GONE, videos.getVisibility());
    }
}

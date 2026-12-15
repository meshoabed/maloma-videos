package eg.meshoabed.maloma;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.webkit.WebView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.shadows.ShadowWebView;

/**
 * التطبيق بيفتح من غير ما يقع، وبيفتح على مكتبة الفيديوهات على طول.
 * أي غلط في الشاشة الأولى يفشل البناء هنا، مش على موبايل المستخدم.
 */
@RunWith(RobolectricTestRunner.class)
public class StartupTest {

    @Test
    public void activityStartsOnTheVideoLibrary() {
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertNotNull(activity);

        WebView web = activity.findViewById(R.id.web);
        assertNotNull(web);
        assertEquals("the library should be on screen at launch", View.VISIBLE, web.getVisibility());

        View error = activity.findViewById(R.id.error_view);
        assertNotNull(error);
        assertEquals("no error screen at launch", View.GONE, error.getVisibility());

        View javaTab = activity.findViewById(R.id.tab_java);
        assertNotNull("the java tab should be there", javaTab);
        WebView java = activity.findViewById(R.id.web_java);
        assertNotNull(java);
        assertEquals("the java section starts hidden", View.GONE, java.getVisibility());

        ShadowWebView shadow = Shadows.shadowOf(web);
        String url = shadow.getLastLoadedUrl();
        assertNotNull("the library page should be loading", url);
        assertTrue("loaded " + url, url.contains("meshoabed.github.io/maloma-videos"));
    }
}

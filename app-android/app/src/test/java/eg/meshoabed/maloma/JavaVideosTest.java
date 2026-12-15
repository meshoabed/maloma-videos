package eg.meshoabed.maloma;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/**
 * فيديوهات جافا بتتطلع من ليستة المكتبة نفسها.
 * الليستة دي هي نفس الشكل اللي الموقع بيستخدمه، فالتست بيشتغل على نفس الشكل.
 */
@RunWith(RobolectricTestRunner.class)
public class JavaVideosTest {

    private static final String LIBRARY = "const VIDEOS = [\n"
            + "  { n:'108', title:'درس جافا الأول', dir:'java-01-what-is-java', file:'what-is-java-1080x1920.mp4',"
            + " poster:'poster.jpg', duration:'0:49', date:'2026-12-15', status:'جاهز', tag:'جافا' },\n"
            + "  { n:'095', title:'حاجة كوتلن', dir:'095-button-press', file:'x.mp4', poster:'poster.jpg',"
            + " duration:'0:35', date:'2026-12-14', status:'جاهز' },\n"
            + "  { n:'109', title:'درس جافا التاني', dir:'java-02-setup', file:'setup-1080x1920.mp4',"
            + " poster:'poster.jpg', duration:'0:52', date:'2026-12-15', status:'جاهز' },\n"
            + "];\n";

    @Test
    public void onlyJavaVideosArePickedUp() throws Exception {
        JSONArray videos = new JSONObject(JavaVideos.parseFromLibraryHtml(LIBRARY)).getJSONArray("videos");
        assertEquals(2, videos.length());
        assertEquals("درس جافا الأول", videos.getJSONObject(0).getString("title"));
        assertEquals("درس جافا التاني", videos.getJSONObject(1).getString("title"));
    }

    @Test
    public void videosCarryNoNumbers() throws Exception {
        JSONArray videos = new JSONObject(JavaVideos.parseFromLibraryHtml(LIBRARY)).getJSONArray("videos");
        for (int i = 0; i < videos.length(); i++) {
            assertFalse("a lesson number leaked into the java list", videos.getJSONObject(i).has("n"));
        }
    }

    @Test
    public void entriesKeepWhatThePlayerNeeds() throws Exception {
        JSONArray videos = new JSONObject(JavaVideos.parseFromLibraryHtml(LIBRARY)).getJSONArray("videos");
        JSONObject first = videos.getJSONObject(0);
        assertEquals("java-01-what-is-java", first.getString("dir"));
        assertEquals("what-is-java-1080x1920.mp4", first.getString("file"));
        assertEquals("poster.jpg", first.getString("poster"));
        assertEquals("0:49", first.getString("duration"));
    }

    @Test
    public void aPageWithoutTheListIsEmptyNotBroken() throws Exception {
        assertTrue(JavaVideos.parseFromLibraryHtml("<html>nothing here</html>").contains("\"videos\":[]"));
        assertTrue(JavaVideos.parseFromLibraryHtml(null).contains("\"videos\":[]"));
    }
}

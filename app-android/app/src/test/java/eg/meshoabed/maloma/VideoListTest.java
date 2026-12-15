package eg.meshoabed.maloma;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/** فيديوهات جافا بتيجي من ليستة واحدة على الموقع، والشكل اللي الصفحة بتاخده. */
@RunWith(RobolectricTestRunner.class)
public class VideoListTest {

    private static final String LIST = "{"
            + "\"videos\":["
            + "{\"title\":\"جافا إيه أصلاً؟\",\"dir\":\"java-01-what-is-java\","
            + "\"file\":\"what-is-java-1080x1920.mp4\",\"poster\":\"poster.jpg\",\"duration\":\"0:49\"},"
            + "{\"title\":\"نزّل الجافا\",\"dir\":\"java-02-install-and-run\","
            + "\"file\":\"install-1080x1920.mp4\",\"poster\":\"poster.jpg\",\"duration\":\"0:52\"}"
            + "]}";

    private JSONArray parsed(String body) throws Exception {
        return new JSONObject(VideoList.parse(body)).getJSONArray("videos");
    }

    @Test
    public void theListKeepsEveryVideoInOrder() throws Exception {
        JSONArray videos = parsed(LIST);
        assertEquals(2, videos.length());
        assertEquals("جافا إيه أصلاً؟", videos.getJSONObject(0).getString("title"));
        assertEquals("نزّل الجافا", videos.getJSONObject(1).getString("title"));
    }

    @Test
    public void videosCarryNoNumbers() throws Exception {
        JSONArray videos = parsed(LIST);
        for (int i = 0; i < videos.length(); i++) {
            assertFalse("a lesson number leaked into the java list", videos.getJSONObject(i).has("n"));
        }
    }

    @Test
    public void entriesKeepWhatThePlayerNeeds() throws Exception {
        JSONObject first = parsed(LIST).getJSONObject(0);
        assertEquals("java-01-what-is-java", first.getString("dir"));
        assertEquals("what-is-java-1080x1920.mp4", first.getString("file"));
        assertEquals("poster.jpg", first.getString("poster"));
        assertEquals("0:49", first.getString("duration"));
    }

    @Test
    public void anIncompleteEntryIsSkippedNotShownBroken() throws Exception {
        String list = "{\"videos\":[{\"title\":\"من غير ملف\",\"dir\":\"x\"},"
                + "{\"title\":\"سليم\",\"dir\":\"java-03\",\"file\":\"a.mp4\"}]}";
        JSONArray videos = parsed(list);
        assertEquals(1, videos.length());
        assertEquals("سليم", videos.getJSONObject(0).getString("title"));
    }

    @Test
    public void aBrokenOrMissingListIsEmptyNotACrash() {
        assertTrue(VideoList.parse(null).contains("\"videos\":[]"));
        assertTrue(VideoList.parse("not json").contains("\"videos\":[]"));
        assertTrue(VideoList.parse("{\"videos\":[]}").contains("\"videos\":[]"));
        assertTrue(VideoList.cachedJson(VideoList.JAVA_URL).contains("\"videos\":[]"));
    }
}

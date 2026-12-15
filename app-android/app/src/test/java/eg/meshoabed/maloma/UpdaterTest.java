package eg.meshoabed.maloma;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/** التحديث من جوه التطبيق: مقارنة النسخ وقراية ملف النسخة. */
@RunWith(RobolectricTestRunner.class)
public class UpdaterTest {

    private static final String FILE = "{\"versionCode\":12,\"versionName\":\"2.0\","
            + "\"apk\":\"https://github.com/meshoabed/maloma-videos/releases/latest/download/maloma-videos.apk\"}";

    @Test
    public void onlyAHigherVersionIsAnUpdate() {
        assertTrue(Updater.isNewer(11, 12));
        assertFalse(Updater.isNewer(12, 12));
        assertFalse(Updater.isNewer(12, 11));
    }

    @Test
    public void theVersionFileIsReadable() {
        Updater.Info info = Updater.parse(FILE);
        assertNotNull(info);
        assertEquals(12, info.code);
        assertEquals("2.0", info.name);
        assertTrue(info.apk.endsWith("maloma-videos.apk"));
    }

    @Test
    public void aBrokenVersionFileNeverTriggersAnUpdate() {
        assertNull(Updater.parse(null));
        assertNull(Updater.parse("not json"));
        assertNull(Updater.parse("{}"));
        assertNull(Updater.parse("{\"versionCode\":12}"));
        assertNull(Updater.parse("{\"apk\":\"https://x/y.apk\"}"));
    }
}

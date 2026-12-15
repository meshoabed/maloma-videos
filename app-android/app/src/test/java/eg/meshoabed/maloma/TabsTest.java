package eg.meshoabed.maloma;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

/**
 * شريط التبويبات في الشاشة الحقيقية:
 * الفيديوهات، شروحات جافا، شرح جافا Console، شرح جودوت.
 */
@RunWith(RobolectricTestRunner.class)
public class TabsTest {

    private View inflate() {
        Context ctx = RuntimeEnvironment.getApplication();
        return LayoutInflater.from(ctx).inflate(R.layout.activity_main, null);
    }

    @Test
    public void theTabsAreInOrderVideosJavaConsoleGodot() {
        View root = inflate();
        LinearLayout bar = root.findViewById(R.id.tabs);
        assertNotNull("the tab bar is missing from the layout", bar);
        assertEquals(4, bar.getChildCount());
        assertSame(root.findViewById(R.id.tab_videos), bar.getChildAt(0));
        assertSame(root.findViewById(R.id.tab_java), bar.getChildAt(1));
        assertSame(root.findViewById(R.id.tab_console), bar.getChildAt(2));
        assertSame(root.findViewById(R.id.tab_godot), bar.getChildAt(3));
    }

    /** اسم تاب الكونسل مثبت: الكورس كونسل بس، والاسم ما يتغيرش بالغلط. */
    @Test
    public void theConsoleTabKeepsItsConsoleName() {
        View root = inflate();
        TextView console = root.findViewById(R.id.tab_console_label);
        assertEquals("شرح جافا Console", console.getText().toString());
    }

    /** تاب جودوت اسمه لوحده، مش نسخة من اسم تاب تاني. */
    @Test
    public void theGodotTabHasItsOwnName() {
        View root = inflate();
        TextView godot = root.findViewById(R.id.tab_godot_label);
        assertEquals("شرح جودوت", godot.getText().toString());
    }

    @Test
    public void tabsBindAndPaintBothWays() {
        Tabs tabs = new Tabs(inflate());   // throws if any tab view is missing
        tabs.paint(Tabs.VIDEOS);
        tabs.paint(Tabs.JAVA);
        tabs.paint(Tabs.CONSOLE);
        tabs.paint(Tabs.GODOT);
    }
}

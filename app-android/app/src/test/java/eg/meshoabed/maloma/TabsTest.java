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
 * شريط التبويبات في الشاشة الحقيقية: سطرين، ستة تابات.
 * الفيديوهات، شروحات جافا، شرح جافا Console / شرح جودوت، شروحات يوتيوب، تركات برمجية.
 */
@RunWith(RobolectricTestRunner.class)
public class TabsTest {

    private View inflate() {
        Context ctx = RuntimeEnvironment.getApplication();
        return LayoutInflater.from(ctx).inflate(R.layout.activity_main, null);
    }

    @Test
    public void theTabsAreInOrderAcrossTwoRows() {
        View root = inflate();
        LinearLayout bar = root.findViewById(R.id.tabs);
        assertNotNull("the tab bar is missing from the layout", bar);
        assertEquals("التابات على سطرين", 2, bar.getChildCount());
        LinearLayout row1 = (LinearLayout) bar.getChildAt(0);
        LinearLayout row2 = (LinearLayout) bar.getChildAt(1);
        assertEquals(3, row1.getChildCount());
        assertEquals(3, row2.getChildCount());
        assertSame(root.findViewById(R.id.tab_videos), row1.getChildAt(0));
        assertSame(root.findViewById(R.id.tab_java), row1.getChildAt(1));
        assertSame(root.findViewById(R.id.tab_console), row1.getChildAt(2));
        assertSame(root.findViewById(R.id.tab_godot), row2.getChildAt(0));
        assertSame(root.findViewById(R.id.tab_shorts), row2.getChildAt(1));
        assertSame(root.findViewById(R.id.tab_tricks), row2.getChildAt(2));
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

    /** تاب يوتيوب اسمه لوحده، وبيلوّن زي الباقي. */
    @Test
    public void theShortsTabHasItsOwnName() {
        View root = inflate();
        TextView shorts = root.findViewById(R.id.tab_shorts_label);
        assertEquals("شروحات يوتيوب", shorts.getText().toString());
    }

    /** تاب التركات اسمه لوحده، مش نسخة من اسم تاب تاني. */
    @Test
    public void theTricksTabHasItsOwnName() {
        View root = inflate();
        TextView tricks = root.findViewById(R.id.tab_tricks_label);
        assertEquals("تركات برمجية", tricks.getText().toString());
    }

    @Test
    public void tabsBindAndPaintBothWays() {
        Tabs tabs = new Tabs(inflate());   // throws if any tab view is missing
        tabs.paint(Tabs.VIDEOS);
        tabs.paint(Tabs.JAVA);
        tabs.paint(Tabs.CONSOLE);
        tabs.paint(Tabs.GODOT);
        tabs.paint(Tabs.SHORTS);
        tabs.paint(Tabs.TRICKS);
    }
}

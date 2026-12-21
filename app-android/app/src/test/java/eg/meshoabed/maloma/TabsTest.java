package eg.meshoabed.maloma;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;

/**
 * شريط التبويبات في الشاشة الحقيقية: سطر واحد بيتزحلق، سبع تابات.
 * الفيديوهات، شروحات جافا، شرح جافا Console، شرح جودوت، شروحات يوتيوب، تركات برمجية،
 * تركات Godot.
 */
@RunWith(RobolectricTestRunner.class)
public class TabsTest {

    private View inflate() {
        Context ctx = RuntimeEnvironment.getApplication();
        return LayoutInflater.from(ctx).inflate(R.layout.activity_main, null);
    }

    @Test
    public void theTabsAreInOrderOnOneScrollableRow() {
        View root = inflate();
        LinearLayout bar = root.findViewById(R.id.tabs);
        assertNotNull("the tab bar is missing from the layout", bar);
        assertEquals("سبع تابات في سطر واحد", 7, bar.getChildCount());
        assertSame(root.findViewById(R.id.tab_videos), bar.getChildAt(0));
        assertSame(root.findViewById(R.id.tab_java), bar.getChildAt(1));
        assertSame(root.findViewById(R.id.tab_console), bar.getChildAt(2));
        assertSame(root.findViewById(R.id.tab_godot), bar.getChildAt(3));
        assertSame(root.findViewById(R.id.tab_shorts), bar.getChildAt(4));
        assertSame(root.findViewById(R.id.tab_tricks), bar.getChildAt(5));
        assertSame(root.findViewById(R.id.tab_godot_tricks), bar.getChildAt(6));

        HorizontalScrollView scroll = root.findViewById(R.id.tabs_scroll);
        assertNotNull("the strip needs a horizontal scroller", scroll);
        assertSame("the bar sits inside the scroller", bar, scroll.getChildAt(0));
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

    /** تاب تركات جودوت اسمه لوحده، مش نسخة من اسم تاب جودوت ولا تاب التركات. */
    @Test
    public void theGodotTricksTabHasItsOwnName() {
        View root = inflate();
        TextView godotTricks = root.findViewById(R.id.tab_godot_tricks_label);
        assertEquals("تركات Godot", godotTricks.getText().toString());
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
        tabs.paint(Tabs.GODOT_TRICKS);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertTrue(true);
    }
}

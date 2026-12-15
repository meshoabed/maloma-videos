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

/** شريط التبويبات في الشاشة الحقيقية: الفيديوهات الأول، وشروحات جافا بعده. */
@RunWith(RobolectricTestRunner.class)
public class TabsTest {

    private View inflate() {
        Context ctx = RuntimeEnvironment.getApplication();
        return LayoutInflater.from(ctx).inflate(R.layout.activity_main, null);
    }

    @Test
    public void theTabsAreInOrderVideosJavaConsole() {
        View root = inflate();
        LinearLayout bar = root.findViewById(R.id.tabs);
        assertNotNull("the tab bar is missing from the layout", bar);
        assertEquals(3, bar.getChildCount());
        assertSame(root.findViewById(R.id.tab_videos), bar.getChildAt(0));
        assertSame(root.findViewById(R.id.tab_java), bar.getChildAt(1));
        assertSame(root.findViewById(R.id.tab_console), bar.getChildAt(2));
    }

    /**
     * التاب التالت اسمه «شرح جافا Console» ويفضل زي ما هو: الكورس كونسل بس.
     * التست ده بيثبت الاسم عشان ما يتغيرش بالغلط.
     */
    @Test
    public void theConsoleTabKeepsItsConsoleName() {
        View root = inflate();
        TextView console = root.findViewById(R.id.tab_console_label);
        assertEquals("شرح جافا Console", console.getText().toString());
    }

    @Test
    public void tabsBindAndPaintBothWays() {
        Tabs tabs = new Tabs(inflate());   // throws if any tab view is missing
        tabs.paint(Tabs.VIDEOS);
        tabs.paint(Tabs.JAVA);
        tabs.paint(Tabs.CONSOLE);
    }
}

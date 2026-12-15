package eg.meshoabed.maloma;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;

/**
 * شريط التبويبات في الشاشة الحقيقية: الدروس الأول، والفيديوهات بعده.
 * التست ده بيمسك أي غلط في الشريط قبل ما يوصل للموبايل.
 */
@RunWith(RobolectricTestRunner.class)
public class TabsTest {

    private View inflate() {
        Context ctx = RuntimeEnvironment.getApplication();
        return LayoutInflater.from(ctx).inflate(R.layout.activity_main, null);
    }

    @Test
    public void lessonsIsTheFirstTabAndVideosIsSecond() {
        View root = inflate();
        LinearLayout bar = root.findViewById(R.id.tabs);
        assertNotNull("the tab bar is missing from the layout", bar);
        assertEquals(2, bar.getChildCount());
        assertSame(root.findViewById(R.id.tab_lessons), bar.getChildAt(0));
        assertSame(root.findViewById(R.id.tab_videos), bar.getChildAt(1));
    }

    @Test
    public void tabsBindAndPaintBothWays() {
        View root = inflate();
        Tabs tabs = new Tabs(root);   // throws if any tab view is missing
        tabs.paint(1);
        tabs.paint(0);
    }
}

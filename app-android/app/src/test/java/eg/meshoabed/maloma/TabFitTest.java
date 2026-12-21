package eg.meshoabed.maloma;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Typeface;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Robolectric;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * سبع تابات على سطر واحد بيتزحلق: كل اسم لازم يقرأ كامل جوه تابه على أضيق شاشة،
 * والتاب المفتوح لازم الشريط يزحلق عليه بدل ما يسيبه بره الشاشة.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w320dp-h470dp-mdpi")
public class TabFitTest {

    private View inflateAndLayOut(Context ctx) {
        View root = LayoutInflater.from(ctx).inflate(R.layout.activity_main, null);
        int width = ctx.getResources().getDisplayMetrics().widthPixels;
        root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        root.layout(0, 0, width, root.getMeasuredHeight());
        return root;
    }

    @Test
    public void everyTabLabelFitsInsideItsOwnTab() {
        Context ctx = RuntimeEnvironment.getApplication();
        View root = inflateAndLayOut(ctx);
        LinearLayout bar = root.findViewById(R.id.tabs);
        assertEquals("سبع تابات", 7, bar.getChildCount());
        for (int i = 0; i < bar.getChildCount(); i++) {
            ViewGroup tab = (ViewGroup) bar.getChildAt(i);
            TextView label = (TextView) tab.getChildAt(0);
            // كل الأسماء بتتقاس وهي تقيلة، عشان التاب المفتوح (bold) يبان كامل
            assertEquals(Typeface.BOLD, label.getTypeface().getStyle());
            float need = label.getPaint().measureText(label.getText().toString());
            int room = tab.getWidth() - tab.getPaddingStart() - tab.getPaddingEnd();
            System.out.println("TABFIT " + i + " '" + label.getText()
                    + "' need=" + need + " room=" + room);
            assertTrue("tab '" + label.getText() + "' is cut off: needs " + need
                    + " but has " + room, need <= room);
        }
    }

    /** الشريط أعرض من الشاشة، فبيتزحلق بدل ما يقص أي اسم. */
    @Test
    public void theStripIsWiderThanTheScreenSoItScrolls() {
        Context ctx = RuntimeEnvironment.getApplication();
        View root = inflateAndLayOut(ctx);
        LinearLayout bar = root.findViewById(R.id.tabs);
        HorizontalScrollView scroll = root.findViewById(R.id.tabs_scroll);
        assertTrue("the strip should be wider than the screen: " + bar.getWidth()
                + " vs " + scroll.getWidth(), bar.getWidth() > scroll.getWidth());
    }

    /** التاب المفتوح بيتزحلق الشريط عليه، وأول تاب بيرجّع الشريط للبداية. */
    @Test
    public void theOpenTabIsTheOneTheStripScrollsTo() {
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        View content = activity.findViewById(R.id.content);
        Tabs tabs = new Tabs(content);
        Shadows.shadowOf(Looper.getMainLooper()).idle();

        tabs.paint(Tabs.TRICKS);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals("الشريط لازم يتزحلق على تاب التركات", Tabs.TRICKS, tabs.lastRevealedTab());

        tabs.paint(Tabs.VIDEOS);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals("الشريط لازم يرجع لأول تاب", Tabs.VIDEOS, tabs.lastRevealedTab());
    }
}

package eg.meshoabed.maloma;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * ست تابات على سطرين لازم يقرأوا كلهم على أضيق شاشة.
 * التست بيقيس عرض النص الحقيقي ويقارنه بعرض عمود التاب،
 * عشان ما ينفعش تاب يتقص من غير ما حد ياخد باله.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w320dp-h470dp-mdpi")
public class TabFitTest {

    @Test
    public void everyTabLabelFitsInsideItsColumn() {
        Context ctx = RuntimeEnvironment.getApplication();
        View root = LayoutInflater.from(ctx).inflate(R.layout.activity_main, null);
        int width = ctx.getResources().getDisplayMetrics().widthPixels;
        root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        root.layout(0, 0, width, root.getMeasuredHeight());

        LinearLayout bar = root.findViewById(R.id.tabs);
        int seen = 0;
        for (int r = 0; r < bar.getChildCount(); r++) {
            LinearLayout row = (LinearLayout) bar.getChildAt(r);
            for (int i = 0; i < row.getChildCount(); i++) {
                ViewGroup tab = (ViewGroup) row.getChildAt(i);
                TextView label = (TextView) tab.getChildAt(0);
                label.setTypeface(null, Typeface.BOLD);   // التاب المفتوح بيتقل، وده أعرض حالة
                float need = label.getPaint().measureText(label.getText().toString());
                int have = tab.getWidth();
                System.out.println("TABFIT row" + r + " " + i + " '" + label.getText()
                        + "' need=" + need + " have=" + have);
                assertTrue("tab '" + label.getText() + "' is cut off: needs " + need
                        + " but has " + have, need <= have);
                seen++;
            }
        }
        assertEquals("ست تابات", 6, seen);
    }
}

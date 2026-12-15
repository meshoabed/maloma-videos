package eg.meshoabed.maloma;

import android.graphics.Typeface;
import android.view.View;
import android.widget.TextView;

/**
 * شريط التبويبات: الفيديوهات الأول (وهو اللي بيفتح)، وشروحات جافا بعده.
 * كل الحاجات اللي بتلمس الشريط هنا، عشان تختبر من غير ما تشغّل الشاشة كلها.
 */
final class Tabs {

    private static final int INK = 0xFF20242C;
    private static final int MUTED = 0xFF7A7466;
    private static final int BLUE = 0xFF2F6BFF;
    private static final int CLEAR = 0x00000000;

    final View videosTab;
    final View javaTab;
    private final TextView videosLabel;
    private final TextView javaLabel;
    private final View videosLine;
    private final View javaLine;

    Tabs(View root) {
        videosTab = root.findViewById(R.id.tab_videos);
        javaTab = root.findViewById(R.id.tab_java);
        videosLabel = root.findViewById(R.id.tab_videos_label);
        javaLabel = root.findViewById(R.id.tab_java_label);
        videosLine = root.findViewById(R.id.tab_videos_line);
        javaLine = root.findViewById(R.id.tab_java_line);
        if (videosTab == null || javaTab == null
                || videosLabel == null || javaLabel == null
                || videosLine == null || javaLine == null) {
            throw new IllegalStateException("tabs are missing from the layout");
        }
    }

    /** يلوّن الشريط حسب التبويب المفتوح: 0 فيديوهات، 1 شروحات جافا. */
    void paint(int which) {
        boolean java = which == 1;
        videosLabel.setTextColor(java ? MUTED : INK);
        javaLabel.setTextColor(java ? INK : MUTED);
        videosLabel.setTypeface(null, java ? Typeface.NORMAL : Typeface.BOLD);
        javaLabel.setTypeface(null, java ? Typeface.BOLD : Typeface.NORMAL);
        videosLine.setBackgroundColor(java ? CLEAR : BLUE);
        javaLine.setBackgroundColor(java ? BLUE : CLEAR);
    }
}

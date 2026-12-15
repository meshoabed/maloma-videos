package eg.meshoabed.maloma;

import android.graphics.Typeface;
import android.view.View;
import android.widget.TextView;

/**
 * شريط التبويبات: الدروس الأول، والفيديوهات بعده.
 * كل الحاجات اللي بتلمس الشريط هنا، عشان تختبر من غير ما تشغّل الشاشة كلها.
 */
final class Tabs {

    private static final int INK = 0xFF20242C;
    private static final int MUTED = 0xFF7A7466;
    private static final int BLUE = 0xFF2F6BFF;
    private static final int CLEAR = 0x00000000;

    final View videosTab;
    final View lessonsTab;
    private final TextView videosLabel;
    private final TextView lessonsLabel;
    private final View videosLine;
    private final View lessonsLine;

    Tabs(View root) {
        videosTab = root.findViewById(R.id.tab_videos);
        lessonsTab = root.findViewById(R.id.tab_lessons);
        videosLabel = root.findViewById(R.id.tab_videos_label);
        lessonsLabel = root.findViewById(R.id.tab_lessons_label);
        videosLine = root.findViewById(R.id.tab_videos_line);
        lessonsLine = root.findViewById(R.id.tab_lessons_line);
        if (videosTab == null || lessonsTab == null
                || videosLabel == null || lessonsLabel == null
                || videosLine == null || lessonsLine == null) {
            throw new IllegalStateException("tabs are missing from the layout");
        }
    }

    /** يلوّن الشريط حسب التبويب المفتوح: 1 دروس، 0 فيديوهات. */
    void paint(int which) {
        boolean lessons = which == 1;
        videosLabel.setTextColor(lessons ? MUTED : INK);
        lessonsLabel.setTextColor(lessons ? INK : MUTED);
        videosLabel.setTypeface(null, lessons ? Typeface.NORMAL : Typeface.BOLD);
        lessonsLabel.setTypeface(null, lessons ? Typeface.BOLD : Typeface.NORMAL);
        videosLine.setBackgroundColor(lessons ? CLEAR : BLUE);
        lessonsLine.setBackgroundColor(lessons ? BLUE : CLEAR);
    }
}

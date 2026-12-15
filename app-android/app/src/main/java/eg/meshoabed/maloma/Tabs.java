package eg.meshoabed.maloma;

import android.graphics.Typeface;
import android.view.View;
import android.widget.TextView;

/**
 * شريط التبويبات: الفيديوهات، شروحات جافا، شرح جافا Console.
 * كل الحاجات اللي بتلمس الشريط هنا، عشان تختبر من غير ما تشغّل الشاشة كلها.
 */
final class Tabs {

    static final int VIDEOS = 0;
    static final int JAVA = 1;
    static final int CONSOLE = 2;

    private static final int INK = 0xFF20242C;
    private static final int MUTED = 0xFF7A7466;
    private static final int BLUE = 0xFF2F6BFF;
    private static final int CLEAR = 0x00000000;

    final View videosTab;
    final View javaTab;
    final View consoleTab;
    private final TextView[] labels;
    private final View[] lines;

    Tabs(View root) {
        videosTab = root.findViewById(R.id.tab_videos);
        javaTab = root.findViewById(R.id.tab_java);
        consoleTab = root.findViewById(R.id.tab_console);
        TextView videosLabel = root.findViewById(R.id.tab_videos_label);
        TextView javaLabel = root.findViewById(R.id.tab_java_label);
        TextView consoleLabel = root.findViewById(R.id.tab_console_label);
        View videosLine = root.findViewById(R.id.tab_videos_line);
        View javaLine = root.findViewById(R.id.tab_java_line);
        View consoleLine = root.findViewById(R.id.tab_console_line);
        if (videosTab == null || javaTab == null || consoleTab == null
                || videosLabel == null || javaLabel == null || consoleLabel == null
                || videosLine == null || javaLine == null || consoleLine == null) {
            throw new IllegalStateException("tabs are missing from the layout");
        }
        labels = new TextView[]{videosLabel, javaLabel, consoleLabel};
        lines = new View[]{videosLine, javaLine, consoleLine};
    }

    /** يلوّن الشريط حسب التبويب المفتوح. */
    void paint(int which) {
        for (int i = 0; i < labels.length; i++) {
            boolean on = i == which;
            labels[i].setTextColor(on ? INK : MUTED);
            labels[i].setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
            lines[i].setBackgroundColor(on ? BLUE : CLEAR);
        }
    }
}

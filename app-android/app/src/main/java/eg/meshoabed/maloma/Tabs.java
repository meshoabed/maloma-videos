package eg.meshoabed.maloma;

import android.graphics.Typeface;
import android.view.View;
import android.widget.TextView;

/**
 * شريط التبويبات: الفيديوهات، شروحات جافا، شرح جافا Console، شرح جودوت، شروحات يوتيوب.
 * كل الحاجات اللي بتلمس الشريط هنا، عشان تختبر من غير ما تشغّل الشاشة كلها.
 */
final class Tabs {

    static final int VIDEOS = 0;
    static final int JAVA = 1;
    static final int CONSOLE = 2;
    static final int GODOT = 3;
    static final int SHORTS = 4;

    private static final int INK = 0xFF20242C;
    private static final int MUTED = 0xFF7A7466;
    private static final int BLUE = 0xFF2F6BFF;
    private static final int CLEAR = 0x00000000;

    final View videosTab;
    final View javaTab;
    final View consoleTab;
    final View godotTab;
    final View shortsTab;
    private final TextView[] labels;
    private final View[] lines;

    Tabs(View root) {
        videosTab = root.findViewById(R.id.tab_videos);
        javaTab = root.findViewById(R.id.tab_java);
        consoleTab = root.findViewById(R.id.tab_console);
        godotTab = root.findViewById(R.id.tab_godot);
        shortsTab = root.findViewById(R.id.tab_shorts);
        TextView videosLabel = root.findViewById(R.id.tab_videos_label);
        TextView javaLabel = root.findViewById(R.id.tab_java_label);
        TextView consoleLabel = root.findViewById(R.id.tab_console_label);
        TextView godotLabel = root.findViewById(R.id.tab_godot_label);
        TextView shortsLabel = root.findViewById(R.id.tab_shorts_label);
        View videosLine = root.findViewById(R.id.tab_videos_line);
        View javaLine = root.findViewById(R.id.tab_java_line);
        View consoleLine = root.findViewById(R.id.tab_console_line);
        View godotLine = root.findViewById(R.id.tab_godot_line);
        View shortsLine = root.findViewById(R.id.tab_shorts_line);
        if (videosTab == null || javaTab == null || consoleTab == null || godotTab == null
                || shortsTab == null
                || videosLabel == null || javaLabel == null || consoleLabel == null
                || godotLabel == null || shortsLabel == null || videosLine == null
                || javaLine == null || consoleLine == null || godotLine == null
                || shortsLine == null) {
            throw new IllegalStateException("tabs are missing from the layout");
        }
        labels = new TextView[]{videosLabel, javaLabel, consoleLabel, godotLabel, shortsLabel};
        lines = new View[]{videosLine, javaLine, consoleLine, godotLine, shortsLine};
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

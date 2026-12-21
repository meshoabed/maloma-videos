package eg.meshoabed.maloma;

import android.graphics.Rect;
import android.graphics.Typeface;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.TextView;

/**
 * شريط التبويبات: الفيديوهات، شروحات جافا، شرح جافا Console، شرح جودوت، شروحات يوتيوب،
 * تركات برمجية، تركات Godot.
 * السبعة على سطر واحد بيتزحلق sideways: كل تاب عرضه على قد اسمه، والتاب المفتوح
 * بيتزحلق الشريط نفسه عليه عشان يبان، مش يسيب آخر تاب بره الشاشة.
 * كل الحاجات اللي بتلمس الشريط هنا، عشان تختبر من غير ما تشغّل الشاشة كلها.
 */
final class Tabs {

    static final int VIDEOS = 0;
    static final int JAVA = 1;
    static final int CONSOLE = 2;
    static final int GODOT = 3;
    static final int SHORTS = 4;
    static final int TRICKS = 5;
    static final int GODOT_TRICKS = 6;

    private static final int INK = 0xFF20242C;
    private static final int MUTED = 0xFF7A7466;
    private static final int BLUE = 0xFF2F6BFF;
    private static final int CLEAR = 0x00000000;

    final View videosTab;
    final View javaTab;
    final View consoleTab;
    final View godotTab;
    final View shortsTab;
    final View tricksTab;
    final View godotTricksTab;
    private final HorizontalScrollView scroll;
    private final TextView[] labels;
    private final View[] lines;
    private final View[] tabViews;
    private volatile int lastRevealed = -1;

    Tabs(View root) {
        videosTab = root.findViewById(R.id.tab_videos);
        javaTab = root.findViewById(R.id.tab_java);
        consoleTab = root.findViewById(R.id.tab_console);
        godotTab = root.findViewById(R.id.tab_godot);
        shortsTab = root.findViewById(R.id.tab_shorts);
        tricksTab = root.findViewById(R.id.tab_tricks);
        godotTricksTab = root.findViewById(R.id.tab_godot_tricks);
        scroll = root.findViewById(R.id.tabs_scroll);
        TextView videosLabel = root.findViewById(R.id.tab_videos_label);
        TextView javaLabel = root.findViewById(R.id.tab_java_label);
        TextView consoleLabel = root.findViewById(R.id.tab_console_label);
        TextView godotLabel = root.findViewById(R.id.tab_godot_label);
        TextView shortsLabel = root.findViewById(R.id.tab_shorts_label);
        TextView tricksLabel = root.findViewById(R.id.tab_tricks_label);
        TextView godotTricksLabel = root.findViewById(R.id.tab_godot_tricks_label);
        View videosLine = root.findViewById(R.id.tab_videos_line);
        View javaLine = root.findViewById(R.id.tab_java_line);
        View consoleLine = root.findViewById(R.id.tab_console_line);
        View godotLine = root.findViewById(R.id.tab_godot_line);
        View shortsLine = root.findViewById(R.id.tab_shorts_line);
        View tricksLine = root.findViewById(R.id.tab_tricks_line);
        View godotTricksLine = root.findViewById(R.id.tab_godot_tricks_line);
        if (videosTab == null || javaTab == null || consoleTab == null || godotTab == null
                || shortsTab == null || tricksTab == null || godotTricksTab == null || scroll == null
                || videosLabel == null || javaLabel == null || consoleLabel == null
                || godotLabel == null || shortsLabel == null || tricksLabel == null
                || godotTricksLabel == null
                || videosLine == null || javaLine == null || consoleLine == null
                || godotLine == null || shortsLine == null || tricksLine == null
                || godotTricksLine == null) {
            throw new IllegalStateException("tabs are missing from the layout");
        }
        labels = new TextView[]{videosLabel, javaLabel, consoleLabel, godotLabel, shortsLabel,
                tricksLabel, godotTricksLabel};
        lines = new View[]{videosLine, javaLine, consoleLine, godotLine, shortsLine,
                tricksLine, godotTricksLine};
        tabViews = new View[]{videosTab, javaTab, consoleTab, godotTab, shortsTab,
                tricksTab, godotTricksTab};
    }

    /** يلوّن الشريط حسب التبويب المفتوح، وبيزحلق الشريط عليه. */
    void paint(int which) {
        for (int i = 0; i < labels.length; i++) {
            boolean on = i == which;
            labels[i].setTextColor(on ? INK : MUTED);
            labels[i].setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
            lines[i].setBackgroundColor(on ? BLUE : CLEAR);
        }
        reveal(which);
    }

    /** آخر تاب اتحاولنا نزحلق الشريط عليه (للاختبار). */
    int lastRevealedTab() {
        return lastRevealed;
    }

    private int indexOf(View tab) {
        for (int i = 0; i < tabViews.length; i++) {
            if (tabViews[i] == tab) {
                return i;
            }
        }
        return -1;
    }

    /**
     * بيخلّي التاب المفتوح كامل جوه الشاشة: الشريط بيتزحلق عليه لو كان على الطرف.
     * requestRectangleOnScreen بتخلّي الـ HorizontalScrollView يتحرك بالاتجاه الصح
     * (يمين أو شمال) من غير ما نحسب إحنا اتجاه الشريط.
     */
    private void reveal(final int which) {
        if (which < 0 || which >= tabViews.length) {
            return;
        }
        final View tab = tabViews[which];
        if (tab == null) {
            return;
        }
        attemptReveal(tab, 3);
    }

    /** بنحاول تاني لو التاب لسه ما اتقاسش (أول رسم بيحصل بعد onCreate). */
    private void attemptReveal(final View tab, final int attemptsLeft) {
        if (!scroll.isAttachedToWindow()) {
            revealNow(tab);
            return;
        }
        scroll.post(() -> {
            if (tab.getWidth() == 0) {
                if (attemptsLeft > 1) {
                    attemptReveal(tab, attemptsLeft - 1);
                }
                return;
            }
            revealNow(tab);
        });
    }

    private void revealNow(View tab) {
        lastRevealed = indexOf(tab);
        if (tab.getWidth() == 0) {
            return;   // لسه ما اتقاسش، أول رسم بيبعت النداء تاني
        }
        tab.requestRectangleOnScreen(new Rect(0, 0, tab.getWidth(), tab.getHeight()), true);
    }
}

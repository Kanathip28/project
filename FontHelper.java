package game;

import java.awt.*;

/**
 * FontHelper: จัดการ font ภาษาไทยและ emoji แยกกัน
 */
public class FontHelper {
    private static Font thaiFont = null;
    private static Font emojiFont = null;

    private static final String[] THAI_FONTS = {
        "TH Sarabun New", "Tahoma", "Microsoft Sans Serif",
        "Leelawadee UI", "Leelawadee", "Segoe UI", "Dialog", "SansSerif"
    };

    private static final String[] EMOJI_FONTS = {
        "Segoe UI Emoji", "Apple Color Emoji", "Noto Color Emoji",
        "Segoe UI Symbol", "Dialog"
    };

    public static Font getThai() {
        if (thaiFont != null) return thaiFont;
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        java.util.Set<String> available = new java.util.HashSet<>(
            java.util.Arrays.asList(ge.getAvailableFontFamilyNames())
        );
        for (String name : THAI_FONTS) {
            if (available.contains(name)) {
                thaiFont = new Font(name, Font.PLAIN, 12);
                System.out.println("Thai font: " + name);
                return thaiFont;
            }
        }
        thaiFont = new Font("SansSerif", Font.PLAIN, 12);
        return thaiFont;
    }

    public static Font getEmoji() {
        if (emojiFont != null) return emojiFont;
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        java.util.Set<String> available = new java.util.HashSet<>(
            java.util.Arrays.asList(ge.getAvailableFontFamilyNames())
        );
        for (String name : EMOJI_FONTS) {
            if (available.contains(name)) {
                emojiFont = new Font(name, Font.PLAIN, 12);
                System.out.println("Emoji font: " + name);
                return emojiFont;
            }
        }
        emojiFont = new Font("Dialog", Font.PLAIN, 12);
        return emojiFont;
    }

    public static Font bold(int size)       { return getThai().deriveFont(Font.BOLD,  (float)size); }
    public static Font plain(int size)      { return getThai().deriveFont(Font.PLAIN, (float)size); }
    public static Font emojiBig(int size)   { return getEmoji().deriveFont(Font.PLAIN, (float)size); }

    /** วาด string ที่มีทั้งภาษาไทยและ emoji */
    public static void drawMixed(Graphics2D g, String text, int x, int y, int size) {
        // แบ่ง string เป็น runs: emoji vs ข้อความปกติ
        Font origFont = g.getFont();
        int curX = x;
        StringBuilder buf = new StringBuilder();
        boolean lastWasEmoji = false;

        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            boolean isEmoji = isEmojiCodePoint(cp);

            if (buf.length() > 0 && isEmoji != lastWasEmoji) {
                // flush buffer
                String seg = buf.toString();
                g.setFont(lastWasEmoji ? emojiBig(size) : getThai().deriveFont(g.getFont().getStyle(), (float)size));
                g.drawString(seg, curX, y);
                curX += g.getFontMetrics().stringWidth(seg);
                buf.setLength(0);
            }
            buf.appendCodePoint(cp);
            lastWasEmoji = isEmoji;
            i += Character.charCount(cp);
        }
        if (buf.length() > 0) {
            String seg = buf.toString();
            g.setFont(lastWasEmoji ? emojiBig(size) : getThai().deriveFont(g.getFont().getStyle(), (float)size));
            g.drawString(seg, curX, y);
        }
        g.setFont(origFont);
    }

    private static boolean isEmojiCodePoint(int cp) {
        return (cp >= 0x1F300 && cp <= 0x1FAFF) ||
               (cp >= 0x2600  && cp <= 0x27BF)  ||
               (cp >= 0xFE00  && cp <= 0xFE0F)  ||
               (cp >= 0x1F900 && cp <= 0x1F9FF) ||
               cp == 0x26A1 || cp == 0x2764;
    }
}

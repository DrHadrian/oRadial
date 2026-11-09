package de.drhadrian.oRadial.menu;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.joml.Vector3f;

/**
 * Sizes of the menu's panels and labels, in blocks. Text displays use 1/40 block per font pixel at
 * scale 1. The label width is estimated from the default font's glyph widths (the server can't
 * measure text), which is close enough to place a label beside its icon and to make it clickable.
 */
public final class LabelMetrics {

    /** Labels are text displays at this scale. */
    public static final float LABEL_SCALE = 0.7f;
    /** The panel's side is this much of the icon's size. */
    public static final float PANEL_FACTOR = 1.4f;
    /** Space between a panel and its label. */
    public static final float GAP = 0.03f;
    private static final float PIXEL = 1 / 40f;
    /** A text display's background is one pixel wider than the text on each side. */
    private static final int PADDING = 1;
    /** One line: 9 px font plus the background's top padding. */
    private static final int LINE = 10;

    private LabelMetrics() {
    }

    /** Half the side of the panel behind an icon. */
    public static float panelHalf(final float iconSize) {
        return iconSize * PANEL_FACTOR / 2;
    }

    /** A label's height with its background. */
    public static float height() {
        return LINE * PIXEL * LABEL_SCALE;
    }

    /** A label's estimated width with its background. */
    public static float width(final Component label) {
        final String text = PlainTextComponentSerializer.plainText().serialize(label);
        int pixels = 2 * PADDING;
        for (int i = 0; i < text.length(); i++) {
            pixels += advance(text.charAt(i));
        }
        return pixels * PIXEL * LABEL_SCALE;
    }

    /** Glyph width plus one pixel of spacing, for the default Minecraft font. */
    static int advance(final char c) {
        return switch (c) {
            case 'i', '!', '.', ',', ':', ';', '|', '\'' -> 2;
            case 'l', '`' -> 3;
            case ' ', 't', 'I', '[', ']', '"', '*' -> 4;
            case 'f', 'k', '<', '>', '(', ')', '{', '}' -> 5;
            case '@', '~' -> 7;
            default -> 6;
        };
    }

    /**
     * Where a label sits relative to its icon, in the display's own frame (x is the viewer's right,
     * y up, because the display always faces the viewer). Text displays grow upwards from their
     * position and are centred horizontally, so side labels move by half their width.
     */
    public static Vector3f offset(final RadialLayout.LabelSide side, final Component label, final float iconSize) {
        final float width = width(label);
        final float height = height();
        final float half = panelHalf(iconSize) + GAP;
        return switch (side) {
            case RIGHT -> new Vector3f(half + width / 2, -height / 2, 0);
            case LEFT -> new Vector3f(-half - width / 2, -height / 2, 0);
            case ABOVE -> new Vector3f(0, half, 0);
            case BELOW -> new Vector3f(0, -half - height, 0);
        };
    }

    /**
     * How far from the icon's centre the label reaches, outwards (blocks): the part of the entry
     * that can be looked at to select it, besides the icon itself.
     */
    public static float reach(final RadialLayout.LabelSide side, final Component label, final float iconSize) {
        final float half = panelHalf(iconSize) + GAP;
        return switch (side) {
            case RIGHT, LEFT -> half + width(label);
            case ABOVE, BELOW -> half + height();
        };
    }
}

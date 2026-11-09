package de.drhadrian.oRadial.menu;

import net.kyori.adventure.text.Component;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Labels beside their icon, never over it. */
class LabelOffsetTest {

    @Test
    void sideLabelsStartPastTheIconAndLongerOnesMoveFurther() {
        final Vector3f shortRight = DisplayMenuViews.labelOffset(RadialLayout.LabelSide.RIGHT, Component.text("Stats"), 0.45f);
        final Vector3f longRight = DisplayMenuViews.labelOffset(RadialLayout.LabelSide.RIGHT, Component.text("Copy name"), 0.45f);
        assertTrue(shortRight.x > 0.45f * 1.45f / 2, "starts past the panel");
        assertTrue(longRight.x > shortRight.x, "a centred label moves by half its width");
        final Vector3f left = DisplayMenuViews.labelOffset(RadialLayout.LabelSide.LEFT, Component.text("Stats"), 0.45f);
        assertEquals(-shortRight.x, left.x, 1.0E-6);
        assertEquals(shortRight.y, left.y, 1.0E-6, "side labels are centred on the icon's height");
    }

    @Test
    void bottomLabelsHangBelowTheIcon() {
        final Vector3f below = DisplayMenuViews.labelOffset(RadialLayout.LabelSide.BELOW, Component.text("Message"), 0.45f);
        assertEquals(0, below.x, 1.0E-6);
        assertTrue(below.y < -0.45f * 1.45f / 2);
    }
}

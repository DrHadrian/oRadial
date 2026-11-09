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
        final Vector3f shortRight = LabelMetrics.offset(RadialLayout.LabelSide.RIGHT, Component.text("Stats"), 0.45f);
        final Vector3f longRight = LabelMetrics.offset(RadialLayout.LabelSide.RIGHT, Component.text("Copy name"), 0.45f);
        assertTrue(shortRight.x > LabelMetrics.panelHalf(0.45f), "starts past the panel");
        assertTrue(longRight.x > shortRight.x, "a centred label moves by half its width");
        final Vector3f left = LabelMetrics.offset(RadialLayout.LabelSide.LEFT, Component.text("Stats"), 0.45f);
        assertEquals(-shortRight.x, left.x, 1.0E-6);
        assertEquals(shortRight.y, left.y, 1.0E-6, "side labels are centred on the icon's height");
    }

    @Test
    void bottomLabelsHangBelowTheIcon() {
        final Vector3f below = LabelMetrics.offset(RadialLayout.LabelSide.BELOW, Component.text("Message"), 0.45f);
        assertEquals(0, below.x, 1.0E-6);
        assertTrue(below.y < -LabelMetrics.panelHalf(0.45f));
    }

    @Test
    void narrowLettersAreNarrower() {
        assertTrue(LabelMetrics.width(Component.text("iiii")) < LabelMetrics.width(Component.text("mmmm")));
        assertEquals(LabelMetrics.width(Component.text("ab")), LabelMetrics.width(Component.text("a").append(Component.text("b"))), 1.0E-6,
            "styled parts count as their text");
    }

    @Test
    void theLabelReachesFurtherThanTheIcon() {
        final float reach = LabelMetrics.reach(RadialLayout.LabelSide.RIGHT, Component.text("Message"), 0.35f);
        assertTrue(reach > LabelMetrics.panelHalf(0.35f) + LabelMetrics.width(Component.text("Message")) - 1.0E-6);
    }
}

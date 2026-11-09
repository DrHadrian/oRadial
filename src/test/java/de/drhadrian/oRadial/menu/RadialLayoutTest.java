package de.drhadrian.oRadial.menu;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RadialLayoutTest {

    private static final double EPS = 1.0E-9;
    /** Target at the origin, viewer 3 blocks south (+z), both at the same height. */
    private static final Vec3 CHEST = new Vec3(0, 1, 0);
    private static final Vec3 EYE = new Vec3(0, 1, 3);

    private static void near(final Vec3 expected, final Vec3 actual) {
        assertTrue(expected.distance(actual) < 1.0E-6, "expected " + expected + " but was " + actual);
    }

    @Test
    void theRingFloatsInFrontOfTheTargetFacingTheViewer() {
        final RadialLayout.Ring ring = RadialLayout.around(CHEST, EYE, 4, 1.0);
        near(new Vec3(0, 0, 1), ring.toViewer());
        near(new Vec3(0, 1, RadialLayout.FORWARD), ring.center());
    }

    @Test
    void entryZeroIsOnTopAndTheOthersFollowClockwise() {
        final RadialLayout.Ring ring = RadialLayout.around(CHEST, EYE, 4, 1.0);
        final Vec3 c = ring.center();
        near(c.plus(new Vec3(0, 1, 0)), ring.slots().get(0));      // top
        near(c.plus(ring.right()), ring.slots().get(1));            // right, as the viewer sees it
        near(c.plus(new Vec3(0, -1, 0)), ring.slots().get(2));     // bottom
        near(c.minus(ring.right()), ring.slots().get(3));           // left
    }

    @Test
    void theViewersRightIsOnTheirRight() {
        // Facing north (-z) in Minecraft, east (+x) is on the right.
        final RadialLayout.Ring ring = RadialLayout.around(CHEST, EYE, 4, 1.0);
        near(new Vec3(1, 0, 0), ring.right());
        // Viewer east of the target, facing west: north (-z) is on the right.
        near(new Vec3(0, 0, -1), RadialLayout.around(CHEST, new Vec3(3, 1, 0), 4, 1.0).right());
    }

    @Test
    void everySlotIsOnTheRadius() {
        final RadialLayout.Ring ring = RadialLayout.around(CHEST, new Vec3(2, 2.6, -1.5), 7, 1.3);
        for (final Vec3 slot : ring.slots()) {
            assertEquals(1.3, slot.distance(ring.center()), EPS);
            assertEquals(0, slot.minus(ring.center()).dot(ring.toViewer()), EPS, "in the plane facing the viewer");
        }
    }

    @Test
    void aViewerRightAboveTheTargetStillGetsARing() {
        final RadialLayout.Ring ring = RadialLayout.around(CHEST, new Vec3(0, 5, 0), 3, 1.0);
        assertEquals(3, ring.slots().size());
        assertEquals(1.0, ring.toViewer().length(), EPS);
    }

    @Test
    void atLeastOneEntry() {
        assertThrows(IllegalArgumentException.class, () -> RadialLayout.around(CHEST, EYE, 0, 1.0));
    }

    @Test
    void theEntryLookedAtIsHovered() {
        final RadialLayout.Ring ring = RadialLayout.around(CHEST, EYE, 4, 1.0);
        for (int i = 0; i < 4; i++) {
            final Vec3 direction = ring.slots().get(i).minus(EYE).normalized(Vec3.UP);
            assertEquals(i, RadialLayout.hovered(EYE, direction, ring.slots(), 0.4));
        }
    }

    @Test
    void lookingBetweenOrAwayHoversNothing() {
        final RadialLayout.Ring ring = RadialLayout.around(CHEST, EYE, 4, 1.0);
        final Vec3 atCenter = ring.center().minus(EYE).normalized(Vec3.UP);
        assertEquals(-1, RadialLayout.hovered(EYE, atCenter, ring.slots(), 0.4), "the centre is 1 block from every icon");
        assertEquals(-1, RadialLayout.hovered(EYE, new Vec3(0, 0, 1), ring.slots(), 0.4), "looking away");
    }

    @Test
    void theClosestOfTwoCandidatesWins() {
        final List<Vec3> slots = List.of(new Vec3(0.2, 0, -3), new Vec3(-0.1, 0, -3));
        assertEquals(1, RadialLayout.hovered(new Vec3(0, 0, 0), new Vec3(0, 0, -1), slots, 0.4));
    }

    @Test
    void labelsSitUnderTheirIcon() {
        final RadialLayout.Ring ring = RadialLayout.around(CHEST, EYE, 4, 1.0);
        final Vec3 label = ring.labelAt(0, 0.4);
        assertEquals(ring.slots().get(0).x(), label.x(), EPS);
        assertTrue(label.y() < ring.slots().get(0).y() - 0.2);
    }
}

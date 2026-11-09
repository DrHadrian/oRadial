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
    void entriesGoClockwiseFromHalfAStepRightOfTheTop() {
        final RadialLayout.Ring ring = RadialLayout.around(CHEST, EYE, 4, 1.0);
        final Vec3 c = ring.center();
        final double d = Math.sqrt(0.5);
        near(c.plus(ring.right().times(d)).plus(new Vec3(0, d, 0)), ring.slots().get(0));    // top right
        near(c.plus(ring.right().times(d)).plus(new Vec3(0, -d, 0)), ring.slots().get(1));   // bottom right
        near(c.minus(ring.right().times(d)).plus(new Vec3(0, -d, 0)), ring.slots().get(2));  // bottom left
        near(c.minus(ring.right().times(d)).plus(new Vec3(0, d, 0)), ring.slots().get(3));   // top left
    }

    @Test
    void twoEntriesSitLeftAndRight() {
        final RadialLayout.Ring ring = RadialLayout.around(CHEST, EYE, 2, 1.0);
        near(ring.center().plus(ring.right()), ring.slots().get(0));
        near(ring.center().minus(ring.right()), ring.slots().get(1));
    }

    @Test
    void theTopStaysFreeForTheNameTag() {
        for (int count = 1; count <= MenuSettings.MAX_ENTRIES; count++) {
            final RadialLayout.Ring ring = RadialLayout.around(CHEST, EYE, count, 1.0);
            for (final Vec3 slot : ring.slots()) {
                assertTrue(slot.y() - ring.center().y() < 0.95, count + " entries: nothing straight above the target");
            }
        }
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
            assertEquals(i, RadialLayout.hoveredPoint(EYE, direction, ring.slots(), 0.4));
        }
    }

    @Test
    void lookingBetweenOrAwayHoversNothing() {
        final RadialLayout.Ring ring = RadialLayout.around(CHEST, EYE, 4, 1.0);
        final Vec3 atCenter = ring.center().minus(EYE).normalized(Vec3.UP);
        assertEquals(-1, RadialLayout.hoveredPoint(EYE, atCenter, ring.slots(), 0.4), "the centre is 1 block from every icon");
        assertEquals(-1, RadialLayout.hoveredPoint(EYE, new Vec3(0, 0, 1), ring.slots(), 0.4), "looking away");
    }

    @Test
    void theClosestOfTwoCandidatesWins() {
        final List<Vec3> slots = List.of(new Vec3(0.2, 0, -3), new Vec3(-0.1, 0, -3));
        assertEquals(1, RadialLayout.hoveredPoint(new Vec3(0, 0, 0), new Vec3(0, 0, -1), slots, 0.4));
    }

    @Test
    void labelsGoOnTheOutsideOfTheRing() {
        final RadialLayout.Ring two = RadialLayout.around(CHEST, EYE, 2, 1.0);
        assertEquals(RadialLayout.LabelSide.RIGHT, two.labelSide(0));
        assertEquals(RadialLayout.LabelSide.LEFT, two.labelSide(1));
        final RadialLayout.Ring three = RadialLayout.around(CHEST, EYE, 3, 1.0);
        assertEquals(RadialLayout.LabelSide.RIGHT, three.labelSide(0));
        assertEquals(RadialLayout.LabelSide.BELOW, three.labelSide(1), "the bottom entry of an odd ring");
        assertEquals(RadialLayout.LabelSide.LEFT, three.labelSide(2));
    }

    @Test
    void lookingAtALabelSelectsItsEntry() {
        final RadialLayout.Ring ring = RadialLayout.around(CHEST, EYE, 2, 1.0);
        final List<RadialLayout.Target> targets = RadialLayout.targets(ring, List.of(0.9, 0.9));
        // 0.8 blocks right of the right icon: on its label, far from both icons
        final Vec3 onLabel = ring.slots().get(0).plus(ring.right().times(0.8));
        final Vec3 direction = onLabel.minus(EYE).normalized(Vec3.UP);
        assertEquals(-1, RadialLayout.hoveredPoint(EYE, direction, ring.slots(), 0.35), "too far from the icon alone");
        assertEquals(0, RadialLayout.hovered(EYE, direction, targets, 0.35));
        final Vec3 pastLabel = ring.slots().get(0).plus(ring.right().times(1.5));
        assertEquals(-1, RadialLayout.hovered(EYE, pastLabel.minus(EYE).normalized(Vec3.UP), targets, 0.35));
    }

    /** Panel and frame float at different depths: on screen they must stay centred on each other (no parallax). */
    @Test
    void layersBehindASlotStayOnTheViewersLineOfSight() {
        final Vec3 eye = new Vec3(0.4, 1.9, 3.0);
        final RadialLayout.Ring ring = RadialLayout.around(CHEST, eye, 2, 1.0);
        for (int i = 0; i < 2; i++) {
            final Vec3 toSlot = ring.slots().get(i).minus(eye).normalized(Vec3.UP);
            for (final double depth : new double[]{0.03, 0.05}) {
                final Vec3 toLayer = ring.behind(i, depth).minus(eye).normalized(Vec3.UP);
                assertEquals(1.0, toSlot.dot(toLayer), 1.0E-12, "same direction from the eyes, entry " + i);
                assertEquals(ring.slots().get(i).distance(eye) + depth, ring.behind(i, depth).distance(eye), 1.0E-9);
            }
        }
    }
}

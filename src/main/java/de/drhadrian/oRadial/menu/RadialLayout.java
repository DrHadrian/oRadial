package de.drhadrian.oRadial.menu;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the menu's entries float, and which one the viewer looks at.
 *
 * <p>The ring stands upright between the viewer and the target, a little in front of the target's
 * chest, facing the viewer. Entry 0 is at the top; the others follow clockwise as the viewer sees
 * them. Plain maths, no server objects.
 */
public final class RadialLayout {

    /** How far the ring floats in front of the target, towards the viewer (blocks). */
    public static final double FORWARD = 0.6;

    private RadialLayout() {
    }

    /**
     * The ring for one opening.
     *
     * @param center    the ring's centre (in front of the target's chest), its plane faces {@code toViewer}
     * @param right     the viewer's right along the ring's plane (horizontal, length 1)
     * @param toViewer  horizontal direction from the target to the viewer (length 1)
     * @param slots     one position per entry
     * @param radius    the ring's radius
     */
    public record Ring(Vec3 center, Vec3 right, Vec3 toViewer, List<Vec3> slots, double radius) {

        public Ring {
            slots = List.copyOf(slots);
        }

        /** Where an entry's label floats: under its icon. */
        public Vec3 labelAt(final int slot, final double iconSize) {
            return this.slots.get(slot).minus(Vec3.UP.times(iconSize * 0.5 + 0.18));
        }

        /** Slightly behind a slot (seen from the viewer), for the panel behind an icon. */
        public Vec3 behind(final int slot, final double depth) {
            return this.slots.get(slot).minus(this.toViewer.times(depth));
        }
    }

    /**
     * Lays out {@code count} entries around the target.
     *
     * @param targetChest the point the ring is centred on (the target's chest)
     * @param viewerEye   the viewer's eyes
     */
    public static Ring around(final Vec3 targetChest, final Vec3 viewerEye, final int count, final double radius) {
        if (count < 1) {
            throw new IllegalArgumentException("a ring needs at least one entry");
        }
        final Vec3 flat = new Vec3(viewerEye.x() - targetChest.x(), 0, viewerEye.z() - targetChest.z());
        final Vec3 toViewer = flat.normalized(new Vec3(0, 0, 1));
        // The viewer looks along -toViewer; their right is (-toViewer) x up.
        final Vec3 right = new Vec3(toViewer.z(), 0, -toViewer.x());
        final Vec3 center = targetChest.plus(toViewer.times(FORWARD));
        final List<Vec3> slots = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            final double angle = Math.PI / 2 - i * 2 * Math.PI / count;
            slots.add(center.plus(right.times(Math.cos(angle) * radius)).plus(Vec3.UP.times(Math.sin(angle) * radius)));
        }
        return new Ring(center, right, toViewer, slots, radius);
    }

    /**
     * The entry the viewer looks at: the one closest to their line of sight, if that line passes
     * within {@code hoverRadius} of it and it is in front of them; -1 for none.
     *
     * @param direction where the viewer looks (length 1)
     */
    public static int hovered(final Vec3 eye, final Vec3 direction, final List<Vec3> slots, final double hoverRadius) {
        int best = -1;
        double bestDistance = hoverRadius;
        for (int i = 0; i < slots.size(); i++) {
            final Vec3 toSlot = slots.get(i).minus(eye);
            final double along = toSlot.dot(direction);
            if (along <= 0) {
                continue; // behind the viewer
            }
            final double off = toSlot.minus(direction.times(along)).length();
            if (off <= bestDistance) {
                bestDistance = off;
                best = i;
            }
        }
        return best;
    }
}

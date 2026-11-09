package de.drhadrian.oRadial.support;

import de.drhadrian.oRadial.menu.MenuSettings;
import de.drhadrian.oRadial.menu.MenuView;
import de.drhadrian.oRadial.menu.MenuViews;
import de.drhadrian.oRadial.menu.RadialLayout;
import net.kyori.adventure.text.Component;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Records what the menu shows instead of spawning entities. */
public final class FakeViews implements MenuViews {

    /** One shown menu. */
    public static final class Shown implements MenuView {
        public final Player viewer;
        public final RadialLayout.Ring ring;
        public final List<Component> labels;
        public final List<String> icons;
        public boolean appeared;
        public int highlighted = -1;
        public int removed;
        /** The entry dismissed as chosen (-1: closed without a choice), or -2 when removed without animation. */
        public int dismissedWith = -2;
        public boolean owned = true;
        public float scale;

        Shown(final Player viewer, final RadialLayout.Ring ring, final List<Component> labels, final List<String> icons) {
            this.viewer = viewer;
            this.ring = ring;
            this.labels = List.copyOf(labels);
            this.icons = List.copyOf(icons);
        }

        @Override
        public void appear() {
            this.appeared = true;
        }

        @Override
        public void hover(final int previous, final int now) {
            this.highlighted = now;
        }

        @Override
        public boolean owned() {
            return this.owned;
        }

        @Override
        public void dismiss(final int chosen) {
            this.dismissedWith = chosen;
            this.removed++;
        }

        @Override
        public void remove() {
            this.removed++;
        }
    }

    public final List<Shown> shown = new ArrayList<>();
    /** When false, show() refuses like a ring in another region. */
    public boolean available = true;

    @Override
    public @Nullable MenuView show(final Player viewer, final World world, final RadialLayout.Ring ring, final List<Component> labels,
                                   final List<String> icons, final MenuSettings settings, final float scale) {
        if (!this.available) {
            return null;
        }
        final Shown view = new Shown(viewer, ring, labels, icons);
        view.scale = scale;
        this.shown.add(view);
        return view;
    }

    public Shown last() {
        return this.shown.getLast();
    }
}

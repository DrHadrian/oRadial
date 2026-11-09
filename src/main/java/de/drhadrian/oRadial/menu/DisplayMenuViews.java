package de.drhadrian.oRadial.menu;

import de.drhadrian.oRadial.Threads;
import de.drhadrian.oRadial.text.Palette;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemType;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Shows a menu with display entities that only the viewer can see: per entry an item icon
 * ({@link ItemDisplay}), optionally a dark panel behind it and a label under it ({@link TextDisplay}).
 * They always face the viewer, are lit as by day, never saved with the chunk and carry the
 * {@code oradial:menu} key so they can be recognised.
 */
public final class DisplayMenuViews implements MenuViews {

    /** Ticks the grow and highlight animations take. */
    private static final int ANIMATION_TICKS = 3;
    /** A selected icon grows by this much, its panel and label a little less. */
    private static final float ICON_GROWTH = 1.25f;
    private static final float PANEL_GROWTH = 1.08f;
    /**
     * A text display's background for one space at scale 1 (blocks), measured in game: 3 px glyph
     * + 1 px spacing + 1 px padding = 5 px wide, 10 px high.
     */
    private static final float SPACE_WIDTH = 5 / 40f;
    private static final float SPACE_HEIGHT = 10 / 40f;
    /**
     * The background of a text display is not drawn centred on it: in game it sits about this share
     * of its width to the right (measured on a screenshot), so the panel moves back by that much.
     */
    private static final float PANEL_SHIFT = 0.08f;
    /** Panels and labels share one dark background; the selected entry's turn primary blue together. */
    private static final Color BACKGROUND = Color.fromARGB(0xC0, 0x14, 0x16, 0x1B);
    private static final Color SELECTED = Color.fromARGB(0xD8, Palette.PRIMARY.red(), Palette.PRIMARY.green(), Palette.PRIMARY.blue());
    private static final Color GLOW = Color.fromRGB(Palette.PRIMARY.value());
    /** Label text: the palette's base text, white on the blue of a selected entry. */
    private static final TextColor SELECTED_TEXT = NamedTextColor.WHITE;

    private final Plugin plugin;
    private final Threads threads;
    private final NamespacedKey key;

    public DisplayMenuViews(final Plugin plugin, final Threads threads) {
        this.plugin = plugin;
        this.threads = threads;
        this.key = new NamespacedKey(plugin, "menu");
    }

    /** The key every menu entity carries. */
    public NamespacedKey key() {
        return this.key;
    }

    @Override
    public @Nullable MenuView show(final Player viewer, final World world, final RadialLayout.Ring ring, final List<Component> labels,
                                   final List<String> icons, final MenuSettings settings) {
        final Location center = at(world, ring.center());
        // Folia: the whole ring must be in the viewer's region (it spans at most a few blocks).
        if (!Bukkit.isOwnedByCurrentRegion(center, 1)) {
            return null;
        }
        final float iconSize = (float) settings.iconSize();
        final List<ItemDisplay> iconEntities = new ArrayList<>();
        final List<TextDisplay> panels = new ArrayList<>();
        final List<TextDisplay> labelEntities = new ArrayList<>();
        final List<Vector3f> labelOffsets = new ArrayList<>();
        final List<Entity> all = new ArrayList<>();
        for (int i = 0; i < ring.slots().size(); i++) {
            if (settings.panels()) {
                final float panel = LabelMetrics.panelHalf(iconSize) * 2;
                final TextDisplay entity = this.spawn(viewer, at(world, ring.behind(i, 0.04)), TextDisplay.class, text -> {
                    text.text(Component.text(" "));
                    text.setBackgroundColor(BACKGROUND);
                    text.setTransformation(panelScale(panel, 0.01f));
                });
                panels.add(entity);
                all.add(entity);
            }
            final ItemStack item = item(icons.get(i));
            final ItemDisplay icon = this.spawn(viewer, at(world, ring.slots().get(i)), ItemDisplay.class, display -> {
                display.setItemStack(item);
                display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GUI);
                display.setGlowColorOverride(GLOW);
                display.setTransformation(scale(0.01f, 0));
            });
            iconEntities.add(icon);
            all.add(icon);
            if (settings.labels()) {
                final Component label = labels.get(i);
                final Vector3f offset = LabelMetrics.offset(ring.labelSide(i), label, iconSize);
                final TextDisplay entity = this.spawn(viewer, at(world, ring.slots().get(i)), TextDisplay.class, text -> {
                    text.text(label.color(Palette.TEXT));
                    text.setBackgroundColor(BACKGROUND);
                    text.setShadowed(false);
                    text.setLineWidth(200);
                    text.setTransformation(new Transformation(offset, new AxisAngle4f(), new Vector3f(0.01f), new AxisAngle4f()));
                });
                labelEntities.add(entity);
                labelOffsets.add(offset);
                all.add(entity);
            }
        }
        return new View(this.threads, iconSize, labels, iconEntities, panels, labelEntities, labelOffsets, all);
    }

    private <T extends Display> T spawn(final Player viewer, final Location at, final Class<T> type, final Consumer<T> setup) {
        final T entity = at.getWorld().spawn(at, type, display -> {
            display.setPersistent(false);
            display.setVisibleByDefault(false); // before the spawn is sent: nobody but the viewer ever sees it
            display.getPersistentDataContainer().set(this.key, PersistentDataType.BYTE, (byte) 1);
            display.setBillboard(Display.Billboard.CENTER);
            display.setBrightness(new Display.Brightness(15, 15));
            setup.accept(display);
        });
        viewer.showEntity(this.plugin, entity);
        return entity;
    }

    private static Location at(final World world, final Vec3 point) {
        return new Location(world, point.x(), point.y(), point.z());
    }

    /** The item for an id checked by the config; paper when it doesn't exist (any more). */
    private static ItemStack item(final String id) {
        final NamespacedKey key = NamespacedKey.fromString(id);
        final ItemType type = key == null ? null : RegistryAccess.registryAccess().getRegistry(RegistryKey.ITEM).get(key);
        return (type == null ? ItemType.PAPER : type).createItemStack();
    }

    /** Uniform scale, moved down by {@code down} (text displays grow upwards from their position). */
    private static Transformation scale(final float size, final float down) {
        return new Transformation(new Vector3f(0, -down, 0), new AxisAngle4f(), new Vector3f(size, size, size), new AxisAngle4f());
    }

    /** A square panel of {@code size} blocks from the background of one space, centred on its position. */
    private static Transformation panelScale(final float size, final float grow) {
        final float side = size * grow;
        return new Transformation(new Vector3f(-side * PANEL_SHIFT, -side / 2, 0), new AxisAngle4f(),
            new Vector3f(side / SPACE_WIDTH, side / SPACE_HEIGHT, 1), new AxisAngle4f());
    }

    /** One menu's entities. */
    private record View(Threads threads, float iconSize, List<Component> labels, List<ItemDisplay> icons, List<TextDisplay> panels,
                        List<TextDisplay> labelEntities, List<Vector3f> labelOffsets, List<Entity> all) implements MenuView {

        @Override
        public void appear() {
            for (int i = 0; i < this.icons.size(); i++) {
                this.style(i, false);
            }
        }

        @Override
        public void hover(final int previous, final int now) {
            if (previous >= 0) {
                this.style(previous, false);
            }
            if (now >= 0) {
                this.style(now, true);
            }
        }

        private void style(final int slot, final boolean selected) {
            final ItemDisplay icon = this.icons.get(slot);
            animate(icon, scale(this.iconSize * (selected ? ICON_GROWTH : 1f), 0));
            icon.setGlowing(selected);
            if (!this.panels.isEmpty()) {
                final TextDisplay panel = this.panels.get(slot);
                panel.setBackgroundColor(selected ? SELECTED : BACKGROUND);
                animate(panel, panelScale(LabelMetrics.panelHalf(this.iconSize) * 2, selected ? PANEL_GROWTH : 1f));
            }
            if (!this.labelEntities.isEmpty()) {
                final TextDisplay label = this.labelEntities.get(slot);
                label.setBackgroundColor(selected ? SELECTED : BACKGROUND);
                label.text(this.labels.get(slot).color(selected ? SELECTED_TEXT : Palette.TEXT));
                animate(label, new Transformation(this.labelOffsets.get(slot), new AxisAngle4f(),
                    new Vector3f(LabelMetrics.LABEL_SCALE), new AxisAngle4f()));
            }
        }

        private static void animate(final Display display, final Transformation to) {
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(ANIMATION_TICKS);
            display.setTransformation(to);
        }

        @Override
        public boolean owned() {
            for (final Entity entity : this.all) {
                if (!entity.isValid() || !Bukkit.isOwnedByCurrentRegion(entity)) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public void remove() {
            for (final Entity entity : this.all) {
                this.threads.onEntity(entity, entity::remove, null);
            }
        }
    }
}

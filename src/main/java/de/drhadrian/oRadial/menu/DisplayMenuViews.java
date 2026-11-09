package de.drhadrian.oRadial.menu;

import de.drhadrian.oRadial.Threads;
import de.drhadrian.oRadial.text.Palette;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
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
    /** A selected icon grows by this much. */
    private static final float HOVER_GROWTH = 1.3f;
    /** Labels are text displays at this scale. */
    private static final float LABEL_SCALE = 0.55f;
    /** A text display's background for one space at scale 1 (blocks): 4 px glyph + 1 px padding each side, 10 px high. */
    private static final float SPACE_WIDTH = 6 / 40f;
    private static final float SPACE_HEIGHT = 10 / 40f;
    /** An average character of the default font with its spacing (blocks at scale 1), to place labels beside icons. */
    private static final float CHAR_WIDTH = 6 / 40f;
    /** Space between an icon and its label (blocks). */
    private static final float LABEL_GAP = 0.08f;
    /** The panel is this much larger than the icon. */
    private static final float PANEL_FACTOR = 1.45f;
    private static final Color PANEL = Color.fromARGB(0xA0, 0x10, 0x12, 0x16);
    private static final Color PANEL_HOVER = Color.fromARGB(0xC8, Palette.PRIMARY.red(), Palette.PRIMARY.green(), Palette.PRIMARY.blue());
    private static final Color LABEL_BACKGROUND = Color.fromARGB(0x90, 0x00, 0x00, 0x00);
    private static final Color GLOW = Color.fromRGB(Palette.PRIMARY.value());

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
                final float panel = iconSize * PANEL_FACTOR;
                final TextDisplay entity = this.spawn(viewer, at(world, ring.behind(i, 0.04)), TextDisplay.class, text -> {
                    text.text(Component.text(" "));
                    text.setBackgroundColor(PANEL);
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
                final Vector3f offset = labelOffset(ring.labelSide(i), label, iconSize);
                final TextDisplay entity = this.spawn(viewer, at(world, ring.slots().get(i)), TextDisplay.class, text -> {
                    text.text(label);
                    text.setBackgroundColor(LABEL_BACKGROUND);
                    text.setShadowed(true);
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

    /**
     * Where a label sits relative to its icon, in the display's own frame (x is the viewer's right,
     * y up, because the display always faces the viewer). Text displays grow upwards from their
     * position and are centred horizontally, so side labels move by half their (estimated) width.
     */
    static Vector3f labelOffset(final RadialLayout.LabelSide side, final Component label, final float iconSize) {
        final int chars = PlainTextComponentSerializer.plainText().serialize(label).length();
        final float width = (chars * CHAR_WIDTH + 2 / 40f) * LABEL_SCALE;
        final float height = SPACE_HEIGHT * LABEL_SCALE;
        final float half = iconSize * PANEL_FACTOR / 2 + LABEL_GAP;
        return switch (side) {
            case RIGHT -> new Vector3f(half + width / 2, -height / 2, 0);
            case LEFT -> new Vector3f(-half - width / 2, -height / 2, 0);
            case ABOVE -> new Vector3f(0, half, 0);
            case BELOW -> new Vector3f(0, -half - height, 0);
        };
    }

    /** Uniform scale, moved down by {@code down} (text displays grow upwards from their position). */
    private static Transformation scale(final float size, final float down) {
        return new Transformation(new Vector3f(0, -down, 0), new AxisAngle4f(), new Vector3f(size, size, size), new AxisAngle4f());
    }

    /**
     * The background of a text display is not drawn centred on it: in game it sits about this share
     * of its width to the right (measured on a screenshot), so the panel moves back by that much.
     */
    private static final float PANEL_SHIFT = 0.08f;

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
            animate(icon, scale(this.iconSize * (selected ? HOVER_GROWTH : 1f), 0));
            icon.setGlowing(selected);
            if (!this.panels.isEmpty()) {
                final TextDisplay panel = this.panels.get(slot);
                panel.setBackgroundColor(selected ? PANEL_HOVER : PANEL);
                animate(panel, panelScale(this.iconSize * PANEL_FACTOR, selected ? HOVER_GROWTH : 1f));
            }
            if (!this.labelEntities.isEmpty()) {
                final TextDisplay label = this.labelEntities.get(slot);
                label.text(this.labels.get(slot).color(selected ? Palette.HL : Palette.TEXT));
                animate(label, new Transformation(this.labelOffsets.get(slot), new AxisAngle4f(),
                    new Vector3f(LABEL_SCALE), new AxisAngle4f()));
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

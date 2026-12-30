package de.drhadrian.oRadial.menu;

import de.drhadrian.oRadial.command.Permissions;
import de.drhadrian.oRadial.support.FakeViews;
import de.drhadrian.oRadial.support.PluginTestBase;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.translation.GlobalTranslator;
import io.papermc.paper.event.player.PlayerArmSwingEvent;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The player menu end to end on a simulated server, with recorded views instead of display entities. */
class MenuServiceTest extends PluginTestBase {

    private PlayerMock viewer;
    private PlayerMock target;
    private PermissionAttachment permissions;

    @BeforeEach
    void players() {
        this.viewer = this.server.addPlayer("Viewer");
        this.target = this.server.addPlayer("Target");
        this.target.setLocation(new Location(this.world, 0.5, 64, 0.5));
        // 3 blocks south of the target, looking north at it
        this.viewer.setLocation(new Location(this.world, 0.5, 64, 3.5, 180, 0));
        this.permissions = this.viewer.addAttachment(this.plugin);
        this.permissions.setPermission(Permissions.PLAYER_MENU, true);
        this.viewer.setSneaking(true);
    }

    private MenuService menus() {
        return this.plugin.menus();
    }

    private FakeViews views() {
        return this.plugin.fakeViews();
    }

    private boolean rightClick(final Player clicker, final Player clicked) {
        // What Paper 26.3 calls for a right-click on an entity: only the "interact at" event.
        final PlayerInteractAtEntityEvent event = new PlayerInteractAtEntityEvent(clicker, clicked, new Vector(0, 1, 0), EquipmentSlot.HAND);
        this.server.getPluginManager().callEvent(event);
        return event.isCancelled();
    }

    private void leftClick(final Player clicker) {
        this.server.getPluginManager().callEvent(new PlayerArmSwingEvent(clicker, EquipmentSlot.HAND));
    }

    private void ticks(final int count) {
        for (int i = 0; i < count; i++) {
            this.server.getScheduler().performOneTick();
        }
    }

    /** Turns the viewer to look at an entry of the last shown menu (or the ring's centre for -1). */
    private void lookAt(final int slot) {
        final RadialLayout.Ring ring = this.views().last().ring;
        final Vec3 point = slot < 0 ? ring.center() : ring.slots().get(slot);
        final Location eye = this.viewer.getEyeLocation();
        final Location at = this.viewer.getLocation();
        at.setDirection(new Vector(point.x() - eye.getX(), point.y() - eye.getY(), point.z() - eye.getZ()));
        this.viewer.setLocation(at);
    }

    private static String plain(final Component message) {
        return PlainTextComponentSerializer.plainText().serialize(GlobalTranslator.render(message, Locale.ENGLISH));
    }

    /** Only message and copy-name: oStats isn't installed, so the stats entry is hidden. */
    private void openMenu() {
        assertTrue(this.rightClick(this.viewer, this.target), "the click is used by the menu");
        assertTrue(this.menus().isOpen(this.viewer.getUniqueId()));
    }

    private void useConfig(final String key, final Object value) throws Exception {
        final File file = new File(this.plugin.getDataFolder(), "config.yml");
        final YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        yaml.set(key, value);
        yaml.save(file);
        this.plugin.reload();
    }

    // ------------------------------------------------------------------ opening

    @Test
    void sneakRightClickOpensTheMenuAroundTheTarget() {
        this.openMenu();
        final FakeViews.Shown shown = this.views().last();
        assertEquals(List.of("minecraft:writable_book", "minecraft:name_tag"), shown.icons, "stats needs oStats");
        assertEquals("Message", plain(shown.labels.get(0)));
        assertEquals("Copy name", plain(shown.labels.get(1)));
        assertTrue(shown.ring.center().z() > 0.5, "in front of the target, towards the viewer");
        this.ticks(MenuService.APPEAR_AT - 1);
        assertFalse(shown.appeared, "the client must see the collapsed state first");
        this.ticks(1);
        assertTrue(shown.appeared);
    }

    @Test
    void labelsFollowTheViewersLanguage() {
        this.viewer.setLocale(Locale.GERMANY);
        this.openMenu();
        assertEquals("Nachricht", plain(this.views().last().labels.get(0)));
    }

    @Test
    void withoutSneakingOrPermissionNothingHappens() {
        this.viewer.setSneaking(false);
        assertFalse(this.rightClick(this.viewer, this.target));
        this.viewer.setSneaking(true);
        this.permissions.setPermission(Permissions.PLAYER_MENU, false);
        assertFalse(this.rightClick(this.viewer, this.target), "a normal right-click without the permission");
        assertTrue(this.views().shown.isEmpty());
    }

    @Test
    void sneakCanBeSwitchedOff() throws Exception {
        this.useConfig("menu.require-sneak", false);
        this.viewer.setSneaking(false);
        this.openMenu();
    }

    @Test
    void notFromTooFarAway() {
        this.viewer.setLocation(new Location(this.world, 0.5, 64, 9.5, 180, 0));
        assertFalse(this.rightClick(this.viewer, this.target));
    }

    @Test
    void anEmptyMenuSaysSo() throws Exception {
        this.useConfig("menu.entries", java.util.Map.of());
        assertTrue(this.rightClick(this.viewer, this.target));
        assertFalse(this.menus().isOpen(this.viewer.getUniqueId()));
        assertEquals("Radial » There is nothing you can do with this player.", plain(this.viewer.nextComponentMessage()));
    }

    @Test
    void aRingThatCantBeShownIsReported() {
        this.views().available = false;
        assertTrue(this.rightClick(this.viewer, this.target));
        assertFalse(this.menus().isOpen(this.viewer.getUniqueId()));
        assertNotNull(this.viewer.nextComponentMessage());
    }

    @Test
    void entriesWithAPermissionAreOnlyShownToThoseWhoHaveIt() throws Exception {
        this.useConfig("menu.entries.copy-name.permission", "oradial.test.copy");
        this.openMenu();
        assertEquals(List.of("minecraft:writable_book"), this.views().last().icons);
    }

    // ------------------------------------------------------------------ hovering and choosing

    @Test
    void lookingAtAnEntryHighlightsIt() {
        this.openMenu();
        this.lookAt(1);
        this.ticks(MenuService.APPEAR_AT - 1);
        assertEquals(-1, this.menus().hovered(this.viewer.getUniqueId()), "nothing to select before the entries are out");
        this.ticks(1);
        assertEquals(1, this.menus().hovered(this.viewer.getUniqueId()));
        assertEquals(1, this.views().last().highlighted);
        this.lookAt(-1);
        this.ticks(1);
        assertEquals(-1, this.views().last().highlighted);
    }

    @Test
    void clickingCopiesTheName() {
        this.openMenu();
        this.lookAt(1);
        this.ticks(MenuService.CLICK_GRACE_TICKS);
        this.leftClick(this.viewer);
        assertFalse(this.menus().isOpen(this.viewer.getUniqueId()));
        assertEquals(1, this.views().last().removed);
        assertEquals(1, this.views().last().dismissedWith, "closes with the chosen entry pulsing");
        assertEquals("Radial » Click to copy: Target", plain(this.viewer.nextComponentMessage()));
    }

    @Test
    void clickingSuggestsTheMessage() {
        this.openMenu();
        this.lookAt(0);
        this.ticks(MenuService.CLICK_GRACE_TICKS);
        this.leftClick(this.viewer);
        assertEquals("Radial » Click to write: /msg Target ", plain(this.viewer.nextComponentMessage()));
    }

    @Test
    void theClickThatOpenedTheMenuDoesntChoose() {
        this.openMenu();
        this.lookAt(1);
        this.ticks(1);
        this.leftClick(this.viewer);
        assertTrue(this.menus().isOpen(this.viewer.getUniqueId()), "too soon after opening");
        assertNull(this.viewer.nextComponentMessage());
    }

    @Test
    void clickingNothingCloses() {
        this.openMenu();
        this.lookAt(-1);
        this.ticks(MenuService.CLICK_GRACE_TICKS);
        this.leftClick(this.viewer);
        assertFalse(this.menus().isOpen(this.viewer.getUniqueId()));
        assertNull(this.viewer.nextComponentMessage(), "nothing chosen, nothing sent");
    }

    @Test
    void commandEntriesRunAsTheViewer() throws Exception {
        this.useConfig("menu.entries.stats.requires-plugin", null);
        this.useConfig("menu.entries.stats.permission", null);
        final List<String> commands = new ArrayList<>();
        this.server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onCommand(final PlayerCommandPreprocessEvent event) {
                commands.add(event.getPlayer().getName() + ": " + event.getMessage());
                event.setCancelled(true);
            }
        }, this.plugin);
        this.openMenu();
        this.lookAt(2);
        this.ticks(MenuService.CLICK_GRACE_TICKS);
        this.leftClick(this.viewer);
        assertEquals(1, commands.size(), commands.toString());
        assertTrue(commands.getFirst().startsWith("Viewer: ") && commands.getFirst().endsWith("profile Target"), commands.toString());
    }

    @Test
    void aPermissionLostWhileOpenIsCheckedOnTheClick() throws Exception {
        this.useConfig("menu.entries.copy-name.permission", "oradial.test.copy");
        this.permissions.setPermission("oradial.test.copy", true);
        this.openMenu();
        this.lookAt(1);
        this.ticks(MenuService.CLICK_GRACE_TICKS);
        this.permissions.setPermission("oradial.test.copy", false);
        this.leftClick(this.viewer);
        assertEquals("Radial » You don't have permission to do that.", plain(this.viewer.nextComponentMessage()));
    }

    // ------------------------------------------------------------------ while open

    @Test
    void theTargetIsNeverHurtByTheViewer() {
        this.openMenu();
        final EntityDamageEvent event = this.target.simulateDamage(2.0, this.viewer);
        assertTrue(event.isCancelled());
    }

    @Test
    void rightClickingAgainChoosesInsteadOfReopening() {
        this.openMenu();
        this.lookAt(1);
        this.ticks(MenuService.CLICK_GRACE_TICKS);
        assertTrue(this.rightClick(this.viewer, this.target));
        assertEquals(1, this.views().shown.size());
        assertFalse(this.menus().isOpen(this.viewer.getUniqueId()));
    }

    // ------------------------------------------------------------------ closing

    @Test
    void closingEverythingWhileTheServerStopsOnlyForgetsTheMenus() {
        this.openMenu();
        this.menus().stoppingCheck(() -> true);
        this.menus().closeAll(); // Folia can't remove entities from its shutdown thread; they are never saved anyway
        assertFalse(this.menus().isOpen(this.viewer.getUniqueId()));
        assertEquals(0, this.views().last().removed, "nothing touched while stopping");
        this.ticks(40);
        assertEquals(0, this.views().last().removed, "and nothing later either");
    }

    @Test
    void closingEverythingRemovesTheMenus() {
        this.openMenu();
        this.menus().closeAll();
        assertFalse(this.menus().isOpen(this.viewer.getUniqueId()));
        assertEquals(1, this.views().last().removed);
    }

    @Test
    void closesAfterTheTimeout() throws Exception {
        this.useConfig("menu.timeout-seconds", 3);
        this.openMenu();
        this.ticks(59);
        assertTrue(this.menus().isOpen(this.viewer.getUniqueId()));
        this.ticks(3);
        assertFalse(this.menus().isOpen(this.viewer.getUniqueId()));
        assertEquals(1, this.views().last().removed);
    }

    @Test
    void closesWhenTheViewerWalksAway() {
        this.openMenu();
        this.viewer.setLocation(new Location(this.world, 0.5, 64, 12.5));
        this.ticks(1);
        assertFalse(this.menus().isOpen(this.viewer.getUniqueId()));
    }

    @Test
    void closesWhenTheTargetWalksAwayOrLeaves() {
        this.openMenu();
        this.target.setLocation(new Location(this.world, 4.5, 64, 0.5));
        this.ticks(1);
        assertFalse(this.menus().isOpen(this.viewer.getUniqueId()));

        this.target.setLocation(new Location(this.world, 0.5, 64, 0.5));
        this.openMenu();
        this.target.kick();
        this.ticks(1);
        assertFalse(this.menus().isOpen(this.viewer.getUniqueId()));
    }

    @Test
    void closesWhenTheViewerLeaves() {
        this.openMenu();
        this.viewer.kick();
        this.ticks(2);
        assertFalse(this.menus().isOpen(this.viewer.getUniqueId()));
        assertEquals(1, this.views().last().removed, "removed exactly once");
        assertEquals(-2, this.views().last().dismissedWith, "no animation for a viewer who left");
    }

    @Test
    void closesWhenItsEntitiesAreInAnotherRegion() {
        this.openMenu();
        this.views().last().owned = false;
        this.ticks(1);
        assertFalse(this.menus().isOpen(this.viewer.getUniqueId()));
    }

    @Test
    void reloadAndDisableCloseEveryMenu() {
        this.openMenu();
        this.plugin.reload();
        assertFalse(this.menus().isOpen(this.viewer.getUniqueId()));
        this.openMenu();
        this.server.getPluginManager().disablePlugin(this.plugin);
        assertEquals(0, this.menus().openCount());
    }

    /** Older servers send a plain event too: it must neither open the menu nor choose twice. */
    @Test
    void thePlainInteractEventDoesNothingByItself() {
        final PlayerInteractEntityEvent plain = new PlayerInteractEntityEvent(this.viewer, this.target, EquipmentSlot.HAND);
        this.server.getPluginManager().callEvent(plain);
        assertFalse(plain.isCancelled());
        assertFalse(this.menus().isOpen(this.viewer.getUniqueId()));
        this.openMenu();
        this.lookAt(1);
        this.ticks(MenuService.CLICK_GRACE_TICKS);
        final PlayerInteractEntityEvent whileOpen = new PlayerInteractEntityEvent(this.viewer, this.target, EquipmentSlot.HAND);
        this.server.getPluginManager().callEvent(whileOpen);
        assertTrue(whileOpen.isCancelled());
        assertTrue(this.menus().isOpen(this.viewer.getUniqueId()), "only the \"interact at\" event chooses");
    }

    @Test
    void theMenuKeepsItsSizeOnScreenAtAnyDistance() {
        this.viewer.setLocation(new Location(this.world, 0.5, 64, 2.5, 180, 0));
        this.openMenu();
        final FakeViews.Shown near = this.views().last();
        this.menus().close(this.viewer.getUniqueId(), MenuService.Reason.CLICKED_NOTHING);
        this.viewer.setLocation(new Location(this.world, 0.5, 64, 5.0, 180, 0));
        this.openMenu();
        final FakeViews.Shown far = this.views().last();
        assertTrue(far.scale > near.scale, near.scale + " vs " + far.scale);
        assertTrue(far.ring.radius() > near.ring.radius());
        assertEquals(MenuService.MIN_SCALE, MenuService.scale(0.1), 1.0E-9);
        assertEquals(MenuService.MAX_SCALE, MenuService.scale(100), 1.0E-9);
        assertEquals(1.0, MenuService.scale(MenuService.REFERENCE_DISTANCE), 1.0E-9);
    }

    @Test
    void closingWithoutAChoiceAnimatesWithoutAPulse() {
        this.openMenu();
        this.lookAt(-1);
        this.ticks(MenuService.CLICK_GRACE_TICKS);
        this.leftClick(this.viewer);
        assertEquals(-1, this.views().last().dismissedWith);
    }

    @Test
    void npcsAndThePlayerThemselvesGetNoMenu() {
        assertFalse(this.rightClick(this.viewer, this.viewer));
        assertTrue(this.views().shown.isEmpty());
    }
}

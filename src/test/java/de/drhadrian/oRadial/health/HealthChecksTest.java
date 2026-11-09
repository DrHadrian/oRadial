package de.drhadrian.oRadial.health;

import de.drhadrian.oRadial.support.PluginTestBase;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The plugin's own status lines on a running (simulated) server. */
class HealthChecksTest extends PluginTestBase {

    private static String plain(final Component component) {
        return HealthCheckRunner.plain(component);
    }

    private void useConfig(final String key, final Object value) throws Exception {
        final File file = new File(this.plugin.getDataFolder(), "config.yml");
        final YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        yaml.set(key, value);
        yaml.save(file);
        this.plugin.reload();
    }

    @Test
    void menuShowsItsEntriesAndOpenMenus() throws Exception {
        final HealthCheck.Result result = new MenuCheck("oradial", this.plugin.menus()).run();
        assertEquals(HealthCheck.State.OK, result.state());
        assertEquals("3 entries · 0 open", plain(result.value()));
    }

    @Test
    void aMenuWithoutEntriesIsAWarning() throws Exception {
        this.useConfig("menu.entries", java.util.Map.of());
        final HealthCheck.Result result = new MenuCheck("oradial", this.plugin.menus()).run();
        assertEquals(HealthCheck.State.WARN, result.state());
    }

    @Test
    void entriesForAMissingPluginAreAWarning() throws Exception {
        final HealthCheck.Result result = new DependenciesCheck("oradial", this.plugin.menus(), this.server.getPluginManager()).run();
        assertEquals(HealthCheck.State.WARN, result.state(), "the default stats entry needs oStats");
        assertEquals("oStats not installed, their menu entries are hidden", plain(result.reason()));
    }

    @Test
    void withoutPluginEntriesThereAreNoDependencies() throws Exception {
        this.useConfig("menu.entries.stats", null);
        final HealthCheck.Result result = new DependenciesCheck("oradial", this.plugin.menus(), this.server.getPluginManager()).run();
        assertEquals(HealthCheck.State.OK, result.state());
        assertEquals("None", plain(result.value()));
    }

    @Test
    void startupChecksFindNothingButTheMissingOptionalPlugin() {
        final HealthReport report = this.plugin.diagnostics().runner().run(true).join();
        final java.util.List<String> ids = report.problems().stream().map(HealthReport.Entry::id).toList();
        assertTrue(ids.contains("dependencies"), ids.toString());
        // The simulated server may report a Minecraft version this release wasn't tested with.
        assertTrue(java.util.Set.of("dependencies", "version").containsAll(ids), report.toString());
    }
}

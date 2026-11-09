package de.drhadrian.oRadial.config;

import de.drhadrian.oRadial.menu.EntryAction;
import de.drhadrian.oRadial.menu.MenuEntry;
import de.drhadrian.oRadial.menu.MenuSettings;
import de.drhadrian.oRadial.support.PluginTestBase;
import de.drhadrian.oRadial.support.RecordingLogger;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Standard test (guideline §13.1): the bundled config.yml loads without a single warning, with the documented defaults. */
class ConfigDefaultsTest extends PluginTestBase {

    static String bundled() {
        try (InputStream in = ConfigDefaultsTest.class.getClassLoader().getResourceAsStream("config.yml")) {
            assertNotNull(in, "config.yml missing");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (final java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    static YamlConfiguration yaml() throws Exception {
        final YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(bundled());
        return yaml;
    }

    static PluginConfig load(final YamlConfiguration yaml, final RecordingLogger log) {
        return PluginConfig.load(yaml, log.logger(), id -> !id.equals("minecraft:not_an_item"));
    }

    @Test
    void bundledConfigLoadsWithoutWarnings() throws Exception {
        final RecordingLogger log = new RecordingLogger();
        assertEquals(List.of(), load(yaml(), log).problems());
        assertEquals(List.of(), log.messages(RecordingLogger.Level.WARN));
        assertEquals(List.of(), log.messages(RecordingLogger.Level.ERROR));
    }

    @Test
    void defaultsAreTheDocumentedOnes() throws Exception {
        final PluginConfig config = load(yaml(), new RecordingLogger());
        assertEquals("Radial", config.prefixName());
        final MenuSettings menu = config.menu();
        assertTrue(menu.requireSneak());
        assertEquals(1.0, menu.radius());
        assertEquals(0.35, menu.iconSize());
        assertEquals(0.35, menu.hoverRadius());
        assertEquals(5.0, menu.maxDistance());
        assertEquals(20, menu.timeoutSeconds());
        assertTrue(menu.panels());
        assertTrue(menu.labels());
        assertTrue(menu.hoverSound());
        assertEquals(List.of(
            new MenuEntry("message", "minecraft:writable_book", EntryAction.SUGGEST, "/msg <player> ", Map.of(), null, null),
            new MenuEntry("copy-name", "minecraft:name_tag", EntryAction.COPY, "<player>", Map.of(), null, null),
            new MenuEntry("stats", "minecraft:clock", EntryAction.COMMAND, "profile <player>", Map.of(), "ostats.command.others", "oStats")),
            menu.entries());
    }

    @Test
    void invalidValuesFallBackToTheDefaultWithAWarning() throws Exception {
        final YamlConfiguration yaml = yaml();
        yaml.set("prefix-name", "");
        yaml.set("menu.radius", 9.0);
        yaml.set("menu.timeout-seconds", "long");
        yaml.set("menu.panels", "yes");
        final RecordingLogger log = new RecordingLogger();
        final PluginConfig config = load(yaml, log);
        assertEquals("Radial", config.prefixName());
        assertEquals(1.0, config.menu().radius());
        assertEquals(20, config.menu().timeoutSeconds());
        assertTrue(config.menu().panels());
        assertEquals(4, config.problems().size(), config.problems().toString());
        assertEquals(4, log.messages(RecordingLogger.Level.WARN).size());
    }

    @Test
    void customEntriesNeedALabelAndValidSettings() throws Exception {
        final YamlConfiguration yaml = yaml();
        yaml.set("menu.entries", null);
        yaml.set("menu.entries.trade.icon", "emerald");
        yaml.set("menu.entries.trade.action", "command");
        yaml.set("menu.entries.trade.value", "/trade <player>");
        yaml.set("menu.entries.trade.label.en", "Trade");
        yaml.set("menu.entries.trade.label.de", "<hl>Handeln");
        yaml.set("menu.entries.nolabel.action", "copy");
        yaml.set("menu.entries.nolabel.value", "<uuid>");
        yaml.set("menu.entries.badaction.action", "explode");
        yaml.set("menu.entries.badaction.value", "x");
        yaml.set("menu.entries.badaction.label.en", "X");
        yaml.set("menu.entries.Upper.action", "copy");
        final RecordingLogger log = new RecordingLogger();
        final PluginConfig config = load(yaml, log);
        assertEquals(List.of(new MenuEntry("trade", "minecraft:emerald", EntryAction.COMMAND, "/trade <player>",
            Map.of("en", "Trade", "de", "<hl>Handeln"), null, null)), config.menu().entries());
        assertEquals(3, config.problems().size(), config.problems().toString());
    }

    @Test
    void anUnknownIconFallsBackToPaper() throws Exception {
        final YamlConfiguration yaml = yaml();
        yaml.set("menu.entries.message.icon", "not_an_item");
        final PluginConfig config = load(yaml, new RecordingLogger());
        assertEquals("minecraft:paper", config.menu().entries().getFirst().icon());
        assertEquals(1, config.problems().size());
    }

    @Test
    void aBrokenPermissionLeavesTheEntryOut() throws Exception {
        final YamlConfiguration yaml = yaml();
        yaml.set("menu.entries.stats.permission", "has spaces");
        final PluginConfig config = load(yaml, new RecordingLogger());
        assertEquals(List.of("message", "copy-name"), config.menu().entries().stream().map(MenuEntry::id).toList(),
            "never shown to everyone by mistake");
    }

    @Test
    void atMostEightEntries() throws Exception {
        final YamlConfiguration yaml = yaml();
        yaml.set("menu.entries", null);
        for (int i = 0; i < 10; i++) {
            yaml.set("menu.entries.e" + i + ".action", "copy");
            yaml.set("menu.entries.e" + i + ".value", "<player>");
            yaml.set("menu.entries.e" + i + ".label.en", "E" + i);
        }
        final PluginConfig config = load(yaml, new RecordingLogger());
        assertEquals(MenuSettings.MAX_ENTRIES, config.menu().entries().size());
        assertEquals(2, config.problems().size());
    }

    @Test
    void unknownEntrySettingsAreReported() throws Exception {
        final YamlConfiguration yaml = yaml();
        yaml.set("menu.entries.message.colour", "red");
        final PluginConfig config = load(yaml, new RecordingLogger());
        assertEquals(3, config.menu().entries().size(), "the entry still works");
        assertEquals("menu.entries.message.colour", config.problems().getFirst().key());
    }

    @Test
    void bundledConfigIsAtTheCurrentVersion() throws Exception {
        assertEquals(ConfigFile.CURRENT_VERSION, yaml().getInt(ConfigFile.VERSION_KEY));
    }

    @Test
    void freshCopyNeedsNoUpdate(@TempDir final Path folder) throws Exception {
        final File file = folder.resolve("config.yml").toFile();
        Files.writeString(file.toPath(), bundled());
        final RecordingLogger log = new RecordingLogger();
        final ConfigFile.Result result = new ConfigFile(file, bundled(), log.logger()).update();
        assertTrue(result.readable());
        assertEquals(List.of(), result.problems(), "no unknown or invalid settings");
        assertEquals(List.of(), result.added());
        assertNull(result.backup());
        assertEquals(bundled(), Files.readString(file.toPath()), "the file is not rewritten");
        assertEquals(List.of(), log.messages(RecordingLogger.Level.WARN));
    }

    @Test
    void thePluginStartsWithoutConfigProblems() {
        assertEquals(List.of(), field(this.plugin, "configProblems", List.class));
    }
}

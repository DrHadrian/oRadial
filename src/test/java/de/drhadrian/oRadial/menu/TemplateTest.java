package de.drhadrian.oRadial.menu;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TemplateTest {

    private static final UUID ID = UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5");

    @Test
    void fillsNameAndUuid() {
        assertEquals("/msg Notch ", Template.fill("/msg <player> ", "Notch", ID));
        assertEquals("lookup " + ID + " Notch", Template.fill("lookup <uuid> <player>", "Notch", ID));
    }

    @Test
    void onlyRealPlayerNamesAreFilledIn() {
        assertTrue(Template.validName("Steve_123"));
        assertFalse(Template.validName("Steve; op Steve"));
        assertFalse(Template.validName("ThisNameIsWayTooLong"));
        assertFalse(Template.validName(""));
        assertThrows(IllegalArgumentException.class, () -> Template.fill("msg <player>", "a b", ID));
    }

    @Test
    void commandsLoseTheirSlash() {
        assertEquals("profile Steve", Template.command(" /profile Steve "));
        assertEquals("profile Steve", Template.command("profile Steve"));
    }

    @Test
    void actionsAreParsedByTheirConfigName() {
        assertEquals(EntryAction.COPY, EntryAction.parse(" Copy "));
        assertNull(EntryAction.parse("explode"));
        assertEquals("suggest", EntryAction.SUGGEST.configName());
    }

    @Test
    void labelsFallBackFromRegionToLanguageToEnglish() {
        final MenuEntry entry = new MenuEntry("trade", "minecraft:emerald", EntryAction.COMMAND, "trade <player>",
            Map.of("en", "Trade", "de", "Handeln", "pt_BR", "Negociar"), null, null);
        assertEquals("Negociar", entry.label("pt_BR"));
        assertEquals("Handeln", entry.label("de_AT"));
        assertEquals("Handeln", entry.label("de"));
        assertEquals("Trade", entry.label("fr"));
        assertNull(new MenuEntry("stats", "minecraft:clock", EntryAction.COMMAND, "profile <player>", Map.of(), null, null).label("de"));
        assertEquals("oradial.entry.stats", new MenuEntry("stats", "minecraft:clock", EntryAction.COMMAND, "x", Map.of(), null, null).langKey());
    }
}

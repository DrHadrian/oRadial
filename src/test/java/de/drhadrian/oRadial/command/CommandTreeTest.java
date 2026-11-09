package de.drhadrian.oRadial.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.CommandNode;
import de.drhadrian.oRadial.Threads;
import de.drhadrian.oRadial.support.PluginTestBase;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.translation.GlobalTranslator;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The real /radial tree in a Brigadier dispatcher: visibility and the standard subcommands. */
class CommandTreeTest extends PluginTestBase {

    /** A command source like the server's, built as a proxy so it keeps compiling when Paper adds methods. */
    private static CommandSourceStack source(final CommandSender sender, final @Nullable Entity executor, final Location location) {
        return (CommandSourceStack) java.lang.reflect.Proxy.newProxyInstance(CommandSourceStack.class.getClassLoader(),
            new Class<?>[]{CommandSourceStack.class}, (proxy, method, args) -> switch (method.getName()) {
                case "getSender" -> sender;
                case "getExecutor" -> executor;
                case "getLocation" -> location;
                case "toString" -> "Source[" + sender.getName() + "]";
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                default -> {
                    if (method.isDefault()) {
                        yield java.lang.reflect.InvocationHandler.invokeDefault(proxy, method, args);
                    }
                    throw new UnsupportedOperationException(method.getName());
                }
            });
    }

    private CommandDispatcher<CommandSourceStack> dispatcher;
    private PlayerMock player;

    @BeforeEach
    void setUpTree() {
        this.dispatcher = new CommandDispatcher<>();
        this.dispatcher.getRoot().addChild(new RadialCommand(this.plugin, new Threads(this.plugin)).build());
        this.player = this.server.addPlayer("Player");
    }

    private CommandSourceStack as(final PlayerMock who) {
        return source(who, who, who.getLocation());
    }

    private void grant(final String... permissions) {
        for (final String permission : permissions) {
            this.player.addAttachment(this.plugin, permission, true);
        }
    }

    private List<String> visible(final CommandSourceStack source) {
        final CommandNode<CommandSourceStack> root = this.dispatcher.getRoot().getChild(RadialCommand.ROOT);
        return root.getChildren().stream().filter(child -> child.canUse(source)).map(CommandNode::getName).sorted().toList();
    }

    private List<String> messages() {
        final List<String> out = new ArrayList<>();
        Component next;
        while ((next = this.player.nextComponentMessage()) != null) {
            out.add(PlainTextComponentSerializer.plainText().serialize(GlobalTranslator.render(next, Locale.ENGLISH)));
        }
        return out;
    }

    @Test
    void rootIsHiddenWithoutAnyPermission() {
        assertFalse(this.dispatcher.getRoot().getChild(RadialCommand.ROOT).canUse(this.as(this.player)));
        this.grant(Permissions.PLAYER_MENU);
        assertTrue(this.dispatcher.getRoot().getChild(RadialCommand.ROOT).canUse(this.as(this.player)),
            "the menu permission alone shows /radial, so players find help");
    }

    @Test
    void playersOnlySeeTheSubcommandsTheyMayUse() {
        this.grant(Permissions.HELP, Permissions.INFO);
        assertEquals(List.of("help", "info"), this.visible(this.as(this.player)));
        this.grant(Permissions.STATUS);
        assertEquals(List.of("help", "info", "status"), this.visible(this.as(this.player)));
    }

    @Test
    void consoleMayUseEverything() {
        final CommandSourceStack console = source(this.server.getConsoleSender(), null, new Location(this.world, 0, 64, 0));
        assertEquals(List.of("help", "info", "reload", "status", "version"), this.visible(console));
    }

    @Test
    void rootWithoutHelpPermissionSaysNoPermission() throws CommandSyntaxException {
        this.grant(Permissions.PLAYER_MENU);
        this.dispatcher.execute("radial", this.as(this.player));
        assertEquals(List.of("Radial » You don't have permission to do that."), this.messages());
    }

    @Test
    void helpListsOnlyAllowedCommands() throws CommandSyntaxException {
        this.grant(Permissions.HELP, Permissions.VERSION);
        this.dispatcher.execute("radial help", this.as(this.player));
        assertEquals(List.of("Radial » Commands",
            "  • /radial help – Shows all commands you can use.",
            "  • /radial version – Shows the plugin and server version."), this.messages());
    }

    @Test
    void infoSaysWhatThePluginDoes() throws CommandSyntaxException {
        this.grant(Permissions.INFO);
        this.dispatcher.execute("radial info", this.as(this.player));
        final List<String> lines = this.messages();
        assertEquals(3, lines.size(), lines.toString());
        assertTrue(lines.get(2).startsWith("Version "), lines.toString());
    }

    @Test
    void reloadReplies() throws CommandSyntaxException {
        this.grant(Permissions.RELOAD);
        this.dispatcher.execute("radial reload", this.as(this.player));
        this.server.getScheduler().performOneTick();
        final List<String> lines = this.messages();
        assertEquals(1, lines.size(), lines.toString());
        // The simulated server's version may be one this release wasn't tested with: then the reply names that problem.
        assertTrue(lines.getFirst().equals("Radial » Configuration and language files reloaded.")
            || lines.getFirst().equals("Radial » Reloaded with 1 problems. Run /radial status for details."), lines.toString());
    }
}

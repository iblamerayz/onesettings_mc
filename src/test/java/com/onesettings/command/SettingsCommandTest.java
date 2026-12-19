package com.onesettings.command;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Set;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;

class SettingsCommandTest {

    private static final Command DUMMY_COMMAND = new Command("settings") {
        @Override
        public boolean execute(CommandSender sender, String commandLabel, String[] args) {
            return true;
        }
    };

    private final SettingsCommand command = new SettingsCommand(null);

    @Test
    void tabCompleteWithUsePermissionOnlySuggestsHelpAndReset() {
        CommandSender sender = senderWithPermissions(Set.of("onesettings.use"));

        assertEquals(
                List.of("help", "reset"),
                command.onTabComplete(sender, DUMMY_COMMAND, "settings", new String[] { "" })
        );
        assertEquals(
                List.of("reset"),
                command.onTabComplete(sender, DUMMY_COMMAND, "settings", new String[] { "RE" })
        );
    }

    @Test
    void tabCompleteWithAdminPermissionOnlySuggestsReload() {
        CommandSender sender = senderWithPermissions(Set.of("onesettings.admin"));

        assertEquals(
                List.of("reload"),
                command.onTabComplete(sender, DUMMY_COMMAND, "settings", new String[] { "" })
        );
        assertEquals(
                List.of("reload"),
                command.onTabComplete(sender, DUMMY_COMMAND, "settings", new String[] { "rel" })
        );
    }

    @Test
    void tabCompleteWithBothPermissionsSuggestsAllSubcommands() {
        CommandSender sender = senderWithPermissions(Set.of("onesettings.use", "onesettings.admin"));

        assertEquals(
                List.of("help", "reset", "reload"),
                command.onTabComplete(sender, DUMMY_COMMAND, "settings", new String[] { "" })
        );
        assertEquals(
                List.of("reset", "reload"),
                command.onTabComplete(sender, DUMMY_COMMAND, "settings", new String[] { "re" })
        );
    }

    @Test
    void tabCompleteWithNoPermissionsOrExtraArgsReturnsEmptyList() {
        CommandSender noPerms = senderWithPermissions(Set.of());
        CommandSender withPerms = senderWithPermissions(Set.of("onesettings.use", "onesettings.admin"));

        assertEquals(
                List.of(),
                command.onTabComplete(noPerms, DUMMY_COMMAND, "settings", new String[] { "" })
        );
        assertEquals(
                List.of(),
                command.onTabComplete(withPerms, DUMMY_COMMAND, "settings", new String[] { "help", "" })
        );
    }

    private static CommandSender senderWithPermissions(Set<String> permissions) {
        return (CommandSender) Proxy.newProxyInstance(
                CommandSender.class.getClassLoader(),
                new Class<?>[] { CommandSender.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "hasPermission" -> args != null && args.length == 1
                            && args[0] instanceof String perm && permissions.contains(perm);
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "toString" -> "TestSender" + permissions;
                    default -> false;
                }
        );
    }
}

package net.enthusia.staff.velocity;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import net.enthusia.staff.domain.alt.AltRelationshipSummary;
import net.enthusia.staff.domain.moderation.CurrentLinkedMinecraftAccount;
import net.enthusia.staff.domain.player.PlayerIdentity;
import net.enthusia.staff.domain.player.PlayerNames;
import net.kyori.adventure.text.Component;

/** Staff-safe text presentation for current verified links and network-derived alt relationships. */
final class AltRelationshipPresentation {
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ISO_OFFSET_DATE_TIME.withZone(ZoneOffset.UTC);

    private AltRelationshipPresentation() {
    }

    static List<Component> render(
            PlayerIdentity target,
            List<CurrentLinkedMinecraftAccount> linkedAccounts,
            boolean linkedAccountsAvailable,
            List<AltRelationshipSummary> relationships,
            Function<UUID, String> names
    ) {
        if (target == null || linkedAccounts == null || relationships == null || names == null) {
            throw new IllegalArgumentException("alt relationship presentation fields must be present");
        }
        List<Component> lines = new ArrayList<>();
        String targetName = staffIdentityLabel(PlayerNames.label(target), target.playerId());
        lines.add(Component.text("Alt review for " + targetName + ":"));
        appendVerifiedLinks(lines, linkedAccounts, linkedAccountsAvailable, names);
        appendNetworkRelationships(lines, relationships, names);
        return List.copyOf(lines);
    }

    private static void appendVerifiedLinks(
            List<Component> lines,
            List<CurrentLinkedMinecraftAccount> linkedAccounts,
            boolean linkedAccountsAvailable,
            Function<UUID, String> names
    ) {
        if (!linkedAccountsAvailable) {
            lines.add(Component.text("Verified linked Minecraft accounts: unavailable."));
            return;
        }
        lines.add(Component.text("Verified linked Minecraft accounts: " + linkedAccounts.size()));
        for (CurrentLinkedMinecraftAccount account : linkedAccounts) {
            String name = account.currentUsername().map(PlayerNames::display)
                    .filter(value -> !PlayerNames.UNKNOWN_PLAYER.equals(value))
                    .orElseGet(() -> staffIdentityLabel(names.apply(account.playerId()), account.playerId()));
            lines.add(Component.text("- " + name + " (linked " + TIMESTAMP.format(account.linkedAt()) + ')'));
        }
    }

    private static void appendNetworkRelationships(
            List<Component> lines,
            List<AltRelationshipSummary> relationships,
            Function<UUID, String> names
    ) {
        lines.add(Component.text("Network relationships: " + relationships.size()));
        for (AltRelationshipSummary relationship : relationships) {
            // Show the player's name when the directory knows it. Accounts the directory
            // has never named use a readable label and the exact UUID in this staff-only
            // review, so different unknown accounts remain distinguishable.
            String displayName = staffIdentityLabel(names.apply(relationship.otherPlayerId()), relationship.otherPlayerId());
            lines.add(Component.text("- " + displayName + " "
                    + relationship.state() + " confidence="
                    + Math.round(relationship.confidence() * 100.0) + "%"
                    + (relationship.lockedUntilReopened() ? " locked" : "")));
        }
    }

    private static String staffIdentityLabel(String username, UUID playerId) {
        String label = PlayerNames.display(username);
        return PlayerNames.UNKNOWN_PLAYER.equals(label) ? label + " (" + playerId + ")" : label;
    }
}

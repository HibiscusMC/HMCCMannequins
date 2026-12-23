package com.hibiscusmc.hmccmannequins.command;

import com.hibiscusmc.hmccmannequins.api.event.MannequinRemoveEvent;
import com.hibiscusmc.hmccmannequins.command.argument.CosmeticId;
import com.hibiscusmc.hmccmannequins.command.argument.SkinIdSuggestions;
import com.hibiscusmc.hmccmannequins.config.Mannequins;
import com.hibiscusmc.hmccmannequins.config.Messages;
import com.hibiscusmc.hmccmannequins.hook.hmccosmetics.CosmeticsHook;
import com.hibiscusmc.hmccmannequins.mannequin.CosmeticView;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinAccess;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinEquipment;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinLimits;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinLookup;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinPlacer;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinRegistry;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinService;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinSkin;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinType;
import com.hibiscusmc.hmccmannequins.mannequin.MannequinTypes;
import com.hibiscusmc.hmccmannequins.mannequin.PlacedMannequin;
import com.hibiscusmc.hmccmannequins.service.ConfigService;
import com.hibiscusmc.hmccmannequins.storage.StoredMannequin;
import com.hibiscusmc.hmccmannequins.util.SchedulerUtil;
import com.hibiscusmc.hmccmannequins.util.TextUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import team.hypox.command.core.annotation.Command;
import team.hypox.command.core.annotation.OptArg;
import team.hypox.command.core.annotation.OrSelf;
import team.hypox.command.core.annotation.Permission;
import team.hypox.command.core.annotation.Range;
import team.hypox.command.core.annotation.Sender;
import team.hypox.command.core.annotation.Suggest;
import team.hypox.command.core.annotation.Suggestions;
import team.hypox.command.core.feedback.CommandFailure;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Singleton
@Command(names = {"mannequins", "mannequin", "hmccmannequins"})
public class MannequinsCommand implements CommandClass {

    @Inject
    private ConfigHolder<Messages> messages;

    @Inject
    private MannequinService service;

    @Inject
    private MannequinPlacer placer;

    @Inject
    private MannequinAccess access;

    @Inject
    private MannequinLookup lookup;

    @Inject
    private MannequinLimits limits;

    @Inject
    private MannequinRegistry registry;

    @Inject
    private CosmeticsHook cosmeticsHook;

    @Inject
    private MannequinTypes types;

    @Inject
    private ConfigService configService;

    @Inject
    private SchedulerUtil scheduler;

    @Inject
    private TextUtil text;

    @Command(names = "give", permission = "hmccmannequins.commands.give")
    public void giveMannequin(@Sender CommandSender sender, Player target, MannequinType type, @OptArg("1") @Range(min = 1, max = 64) int amount) {
        placer.giveItem(target, type, amount);

        Map<String, String> placeholders = Map.of(
                "amount", String.valueOf(amount),
                "type", type.id(),
                "player", target.getName()
        );

        text.send(sender, messages.get().given(), placeholders);
        text.send(target, messages.get().received(), placeholders);
    }

    @Command(names = "trust", permission = "hmccmannequins.commands.trust")
    public void trustPlayer(@Sender Player sender, OfflinePlayer target) {
        PlacedMannequin mannequin = findManageable(sender);
        Map<String, String> placeholders = Map.of("player", displayName(target));

        if (target.getUniqueId().equals(sender.getUniqueId()) || mannequin.isOwnedBy(target.getUniqueId())) {
            throw new CommandFailure(component(messages.get().trustSelf()));
        }

        if (!service.addTrusted(mannequin, target.getUniqueId())) {
            throw new CommandFailure(component(messages.get().alreadyTrusted(), placeholders));
        }

        text.send(sender, messages.get().trustAdded(), placeholders);
    }

    @Command(names = "untrust", permission = "hmccmannequins.commands.untrust")
    public void untrustPlayer(@Sender Player sender, OfflinePlayer target) {
        PlacedMannequin mannequin = findManageable(sender);
        Map<String, String> placeholders = Map.of("player", displayName(target));

        if (!service.removeTrusted(mannequin, target.getUniqueId())) {
            throw new CommandFailure(component(messages.get().notTrusted(), placeholders));
        }

        text.send(sender, messages.get().trustRemoved(), placeholders);
    }

    @Command(names = "trusted", permission = "hmccmannequins.commands.trusted")
    public void listTrusted(@Sender Player sender) {
        PlacedMannequin mannequin = findManageable(sender);

        if (mannequin.trusted().isEmpty()) {
            text.send(sender, messages.get().trustedNone());
            return;
        }

        String names = mannequin.trusted().stream().map(this::displayName).collect(Collectors.joining(", "));

        text.send(sender, messages.get().trustedHeader(), Map.of("players", names));
    }

    @Command(names = "info", permission = "hmccmannequins.commands.info")
    public void showInfo(@Sender Player sender) {
        PlacedMannequin mannequin = findManageable(sender);
        Messages texts = messages.get();
        MannequinEquipment equipment = service.readEquipment(mannequin);
        String owner = mannequin.owner() == null ? texts.serverOwned() : displayName(mannequin.owner());
        String trusted = mannequin.trusted().isEmpty()
                ? texts.infoNothing()
                : mannequin.trusted().stream().map(this::displayName).collect(Collectors.joining(", "));
        String wearing = equipment.isEmpty()
                ? texts.infoNothing()
                : equipment.entries().entrySet().stream()
                        .map(entry -> entry.getKey() + "=" + entry.getValue().cosmeticId())
                        .collect(Collectors.joining(", "));

        text.send(sender, texts.infoHeader(), Map.of("type", mannequin.typeId()));
        text.send(sender, texts.infoOwner(), Map.of("owner", owner));
        text.send(sender, texts.infoTrusted(), Map.of("trusted", trusted));
        text.send(sender, texts.infoWearing(), Map.of("cosmetics", wearing));
    }

    @Command(names = "remove", permission = "hmccmannequins.commands.remove")
    public void removeMannequin(@Sender Player sender) {
        PlacedMannequin mannequin = lookup.findLookedAt(sender)
                .orElseThrow(() -> new CommandFailure(component(messages.get().notLooking())));

        if (placer.removeMannequin(sender, mannequin, MannequinRemoveEvent.Reason.COMMAND)) {
            text.send(sender, messages.get().removed());
        }
    }

    @Command(names = "equip", permission = "hmccmannequins.commands.equip")
    public void equipCosmetic(@Sender Player sender, @CosmeticId String cosmetic, Optional<String> color) {
        String colorHex = color.map(this::requireHexColor).orElse(null);
        CosmeticView view = Objects.requireNonNull(cosmeticsHook.findCosmetic(cosmetic));

        if (colorHex != null && !view.dyeable()) {
            throw new CommandFailure(component(messages.get().notDyeable()));
        }

        PlacedMannequin mannequin = findEditable(sender);

        if (!mannequin.type().allowsSlot(view.slot())) {
            throw new CommandFailure(component(messages.get().slotNotAllowed()));
        }

        if (!service.canEquip(mannequin, view.slot())) {
            throw new CommandFailure(component(messages.get().mannequinFull()));
        }

        if (!service.equipCosmetic(sender, mannequin, view.slot(), view.id(), colorHex)) {
            throw new CommandFailure(component(messages.get().notAllowed()));
        }

        text.send(sender, messages.get().equipped(), Map.of("cosmetic", view.id()));
    }

    @Command(names = "unequip", permission = "hmccmannequins.commands.unequip")
    public void unequipCosmetics(
            @Sender Player sender,
            @Suggestions({"HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS", "MAINHAND", "OFFHAND", "BACKPACK", "BALLOON"}) Optional<String> slot
    ) {
        PlacedMannequin mannequin = findEditable(sender);
        MannequinEquipment equipment = service.readEquipment(mannequin);
        List<String> slots = slot.map(name -> List.of(requireSlot(name)))
                .orElseGet(() -> List.copyOf(equipment.entries().keySet()));

        if (slots.stream().noneMatch(equipment.entries()::containsKey)) {
            throw new CommandFailure(component(messages.get().nothingWorn()));
        }

        int unequipped = 0;

        for (String worn : slots) {
            if (service.unequipSlot(sender, mannequin, worn)) {
                unequipped++;
            }
        }

        if (unequipped == 0) {
            throw new CommandFailure(component(messages.get().notAllowed()));
        }

        text.send(sender, messages.get().unequipped());
    }

    @Command(names = "skin", permission = "hmccmannequins.commands.skin")
    public void changeSkin(@Sender Player sender, @Suggest(SkinIdSuggestions.class) Optional<String> skin) {
        PlacedMannequin mannequin = findEditable(sender);

        if (mannequin.type().model().type() != Mannequins.Model.ModelType.NPC) {
            throw new CommandFailure(component(messages.get().notNpc()));
        }

        if (skin.isEmpty()) {
            service.applySkinChoice(mannequin, null);
            text.send(sender, messages.get().skinReset());
            return;
        }

        String choice = types.encodeSkinChoice(skin.get());

        if (choice == null) {
            throw new CommandFailure(component(messages.get().invalidSkin()));
        }

        service.applySkinChoice(mannequin, choice);

        String shown = MannequinSkin.isDirectTexture(choice) ? messages.get().customSkin() : skin.get();

        text.send(sender, messages.get().skinChanged(), Map.of("skin", shown));
    }

    @Command(names = "list", permission = "hmccmannequins.commands.list")
    public CompletableFuture<Void> listMannequins(@Sender CommandSender sender, @OrSelf @Permission("hmccmannequins.commands.list.others") OfflinePlayer target) {
        UUID uuid = target.getUniqueId();

        return registry.listByOwner(uuid).thenAccept(rows -> scheduler.runSync(() -> sendList(sender, target, rows)));
    }

    @Command(names = "reload", permission = "hmccmannequins.commands.reload")
    public void reloadPlugin(@Sender CommandSender sender) {
        configService.reload();
        service.refreshLoadedMannequins();
        text.send(sender, messages.get().reloaded());
    }

    private void sendList(CommandSender sender, OfflinePlayer target, List<StoredMannequin> rows) {
        Messages texts = messages.get();
        String name = displayName(target);

        if (rows.isEmpty()) {
            text.send(sender, texts.listEmpty(), Map.of("player", name));
            return;
        }

        List<StoredMannequin> alive = registry.removeStaleRows(rows);
        Player online = target.getPlayer();
        String limit = online == null ? "?" : formatLimit(limits.findLimit(online));

        text.send(sender, texts.listHeader(), Map.of("player", name, "count", String.valueOf(alive.size()), "limit", limit));

        for (StoredMannequin row : alive) {
            text.send(sender, texts.listEntry(), Map.of(
                    "type", row.typeId(),
                    "world", row.world(),
                    "x", String.valueOf((int) Math.floor(row.x())),
                    "y", String.valueOf((int) Math.floor(row.y())),
                    "z", String.valueOf((int) Math.floor(row.z()))
            ));
        }
    }

    private String formatLimit(int limit) {
        return limit == MannequinLimits.UNLIMITED ? messages.get().listUnlimited() : String.valueOf(limit);
    }

    private PlacedMannequin findManageable(Player sender) {
        Optional<PlacedMannequin> found = lookup.findLookedAt(sender);

        if (found.isEmpty()) {
            throw new CommandFailure(component(messages.get().notLooking()));
        }

        PlacedMannequin mannequin = found.get();

        if (!access.canManageTrust(sender, mannequin)) {
            throw new CommandFailure(component(messages.get().notOwner()));
        }

        return mannequin;
    }

    private PlacedMannequin findEditable(Player sender) {
        PlacedMannequin mannequin = lookup.findLookedAt(sender)
                .orElseThrow(() -> new CommandFailure(component(messages.get().notLooking())));
        String denial = access.resolveEditDenial(sender, mannequin);

        if (denial != null) {
            throw new CommandFailure(component(denial));
        }

        return mannequin;
    }

    private String requireHexColor(String input) {
        String colorHex = MannequinEquipment.parseHexColor(input);

        if (colorHex == null) {
            throw new CommandFailure(component(messages.get().invalidColor()));
        }

        return colorHex;
    }

    private String requireSlot(String name) {
        String slot = MannequinEquipment.normalizeSlot(name);

        if (slot == null) {
            throw new CommandFailure(component(messages.get().unknownSlot()));
        }

        return slot;
    }

    private String displayName(UUID uuid) {
        String name = Bukkit.getOfflinePlayer(uuid).getName();

        return name == null ? uuid.toString() : name;
    }

    private String displayName(OfflinePlayer player) {
        return player.getName() == null ? player.getUniqueId().toString() : player.getName();
    }

    private Component component(String message) {
        return component(message, Map.of());
    }

    private Component component(String message, Map<String, String> placeholders) {
        return text.render(message, placeholders);
    }
}
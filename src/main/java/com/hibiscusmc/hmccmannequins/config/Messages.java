package com.hibiscusmc.hmccmannequins.config;

import lombok.Getter;
import team.hypox.config.core.annotation.Comment;
import team.hypox.config.core.annotation.Config;

import java.util.LinkedHashMap;
import java.util.Map;

@Getter
@Config
@SuppressWarnings({"FieldMayBeFinal"})
public class Messages {

    private String prefix = "<gradient:#ff6fa5:#ff9a6f>Mannequins</gradient> <dark_gray>»</dark_gray>";

    private String noPlacePermission = "<prefix> <red>You can't place mannequins.";

    private String noTypePermission = "<prefix> <red>You can't use this kind of mannequin.";

    private String unknownType = "<prefix> <red>This kind of mannequin doesn't exist anymore.";

    private String typeDisabled = "<prefix> <red>This kind of mannequin is disabled.";

    private String worldDisabled = "<prefix> <red>You can't place mannequins in this world.";

    private String noSpace = "<prefix> <red>There is no room for a mannequin here.";

    private String limitReached = "<prefix> <red>You already placed <limit> mannequins.";

    private String dataLoading = "<prefix> <red>Your mannequin data is still loading, try again in a moment.";

    private String placeCancelled = "<prefix> <red>You can't place a mannequin here.";

    private String placed = "<prefix> <green>Mannequin placed.";

    private String pickedUp = "<prefix> <yellow>Mannequin picked up.";

    private String removedWithoutItem = "<prefix> <yellow>Mannequin removed. Its type no longer exists, so there is no item to return.";

    private String cannotPickUp = "<prefix> <red>Only the owner can pick this mannequin up.";

    private String notAllowed = "<prefix> <red>You can't edit this mannequin.";

    private String adminOnly = "<prefix> <red>Only staff can edit this mannequin.";

    private String typeRemoved = "<prefix> <red>This mannequin's type no longer exists, so it can't be edited.";

    private String tooFar = "<prefix> <red>You are too far away from this mannequin.";

    private String menuMissing = "<prefix> <red>The menu for this mannequin doesn't exist.";

    private String mannequinFull = "<prefix> <red>This mannequin can't wear any more cosmetics.";

    private String slotNotAllowed = "<prefix> <red>This mannequin can't wear that kind of cosmetic.";

    private String cosmeticNotOwned = "<prefix> <red>You don't own that cosmetic.";

    private String noDyePermission = "<prefix> <red>You can't dye cosmetics.";

    private String equipped = "<prefix> <green>Equipped <cosmetic> on the mannequin.";

    private String unequipped = "<prefix> <yellow>Cosmetics removed from the mannequin.";

    private String invalidColor = "<prefix> <red>Use a color like FF8800.";

    private String notDyeable = "<prefix> <red>That cosmetic can't be dyed.";

    private String unknownSlot = "<prefix> <red>That slot doesn't exist.";

    private String nothingWorn = "<prefix> <red>There is nothing to remove there.";

    private String notNpc = "<prefix> <red>Only NPC mannequins have skins.";

    private String skinChanged = "<prefix> <green>Skin changed to <skin>.";

    private String skinReset = "<prefix> <yellow>Skin reset to the default.";

    private String customSkin = "a custom texture";

    private String invalidSkin = "<prefix> <red>Use a skin name, player name or textures.minecraft.net link.";

    private String given = "<prefix> <green>Gave <amount>x <type> to <player>.";

    private String received = "<prefix> <green>You received <amount>x <type>.";

    private String inventoryFull = "<prefix> <yellow>Your inventory was full, some items were dropped.";

    private String notLooking = "<prefix> <red>Look at a mannequin first.";

    private String notOwner = "<prefix> <red>Only the owner can do that.";

    private String trustAdded = "<prefix> <green><player> can now edit this mannequin.";

    private String trustRemoved = "<prefix> <yellow><player> can no longer edit this mannequin.";

    private String alreadyTrusted = "<prefix> <red><player> is already trusted.";

    private String notTrusted = "<prefix> <red><player> isn't trusted.";

    private String trustSelf = "<prefix> <red>You already own this mannequin.";

    private String trustedHeader = "<prefix> <gray>Trusted players: <white><players>";

    private String trustedNone = "<prefix> <gray>Nobody is trusted on this mannequin.";

    private String infoHeader = "<prefix> <gray>Mannequin <white><type>";

    private String infoOwner = "<gray> Owner: <white><owner>";

    private String infoTrusted = "<gray> Trusted: <white><trusted>";

    private String infoWearing = "<gray> Wearing: <white><cosmetics>";

    private String infoNothing = "none";

    private String serverOwned = "the server";

    private String removed = "<prefix> <yellow>Mannequin removed.";

    private String reloaded = "<prefix> <green>Reloaded the configuration.";

    private String listHeader = "<prefix> <gray><player> has placed <count> of <limit> mannequins.";

    private String listEntry = "<gray> - <white><type> <gray>in <world> at <x>, <y>, <z>";

    private String listUnlimited = "unlimited";

    private String listEmpty = "<prefix> <gray><player> hasn't placed any mannequins.";

    private String playerOnly = "<prefix> <red>Only players can use this.";

    @Comment("Overrides for the messages of the command library, by key. Leave empty for the defaults.")
    private Map<String, String> commands = new LinkedHashMap<>();
}
# HMCCMannequins

An [HMCCosmetics](https://github.com/HibiscusMC/HMCCosmetics) addon that adds mannequins players can place and dress up with their cosmetics.

Right-click a block with a mannequin item to place it, then right-click the mannequin to choose what it wears. Sneak and right-click it to pick it back up. Owners can also trust other players to edit their mannequins.

## Installation

You need:

- Paper 26.3 or above
- Java 25
- [HMCCosmetics](https://www.spigotmc.org/resources/100107/)
- [HibiscusCommons](https://github.com/HibiscusMC/HibiscusCommons)

Drop the jar in your `plugins` folder and restart the server.

There are two types by default, `armor_stand` and `npc`, and neither needs a resource pack. An NPC wears its owner's skin unless you [set another one](#skins).

Only ops can use mannequin types by default. To let everyone use one, give them its permission, like `hmccmannequins.type.armor_stand`.

Then get one with `/mannequins give <player> armor_stand`.

## Commands

`/mannequin` and `/hmccmannequins` also work.

| Command | Description |
| --- | --- |
| `/mannequins give <player> <type> [amount]` | Give a mannequin item |
| `/mannequins trust <player>` | Let a player edit your mannequin |
| `/mannequins untrust <player>` | Stop a player from editing it |
| `/mannequins trusted` | Show who is trusted |
| `/mannequins info` | Show the type, owner and cosmetics |
| `/mannequins remove` | Delete a mannequin without returning the item |
| `/mannequins equip <cosmetic> [color]` | Put a cosmetic on a mannequin, with an optional RRGGBB color |
| `/mannequins unequip [slot]` | Take off one slot, or everything |
| `/mannequins skin [skin]` | Set an NPC's skin by skin id, player name or texture link, or reset it |
| `/mannequins list [player]` | List placed mannequins |
| `/mannequins reload` | Reload the config files |

`trust`, `untrust`, `trusted`, `info`, `remove`, `equip`, `unequip` and `skin` use the mannequin you're looking at. You have to be able to edit it for `equip`, `unequip` and `skin`. For the others, except `remove`, you have to own it or be an admin.

## Permissions

| Permission | Default | Description |
| --- | --- | --- |
| `hmccmannequins.place` | everyone | Place mannequins |
| `hmccmannequins.use` | everyone | Edit mannequins you own or are trusted on |
| `hmccmannequins.type.<type>` | op | Place and edit a type. Use `*` for all of them |
| `hmccmannequins.limit.<number>` | - | Set how many a player can place |
| `hmccmannequins.limit.unlimited` | - | No placement limit |
| `hmccmannequins.admin` | op | Manage every mannequin, with no limit |

Each command also has its own `hmccmannequins.commands.<command>` permission. `give`, `remove`, `equip`, `unequip`, `skin`, `reload` and `list.others` are op only, the rest are for everyone.

## Configuration

- `config.yml`: limits, disabled worlds, storage (H2 or MariaDB) and general settings
- `mannequins.yml`: mannequin types, with their item, model, hitbox and allowed slots
- `messages.yml`: messages, in [MiniMessage](https://docs.papermc.io/adventure/minimessage/format/) format

`model.type` in `mannequins.yml` can be `ARMOR_STAND`, `NPC` or `ITEM`, the last one for custom models.

Players can place 3 mannequins by default. If they have several limit permissions, the highest one is used. Set `limits.stack` to `true` to add them to the default instead.

To add a type, create another entry in `mannequins.yml`. This one only wears armor, two pieces at most:

```yaml
mannequins:
  armor_display:
    model:
      type: ARMOR_STAND
    item:
      material: ARMOR_STAND
      name: "<white>Armor Mannequin"
    allowed-slots: [HELMET, CHESTPLATE, LEGGINGS, BOOTS]
    max-cosmetics: 2
```

Anything you leave out is filled in with the defaults. If you delete a type, its placed mannequins stay in the world but can't be edited anymore.

### Skins

You can predefine NPC skins under `skins` in `mannequins.yml`. Each one can be a player name, a texture value (the "value" on sites like [MineSkin](https://mineskin.org/)) or a `textures.minecraft.net` URL.

```yaml
skins:
  steve: MHF_Steve
  guard: http://textures.minecraft.net/texture/<hash>
```

Set `model.skin` to one of these ids to give a type that skin. It also takes a name, value or URL directly.

`/mannequins skin <skin>` changes a single NPC until it's picked up. It takes a skin id, a player name or a texture URL. Texture values are normally longer than the 256 characters chat allows, so put those in `mannequins.yml`.

Skins set from a URL use the wide-arm model, while a texture value keeps the model stored in it.

## API

Get the API with `HMCCMannequinsAPI.instance()` while the plugin is enabled, and only call it from the main thread.

```java
HMCCMannequinsAPI api = HMCCMannequinsAPI.instance();

api.findMannequin(entity).ifPresent(mannequin -> {
    api.equipCosmetic(player, mannequin, "HELMET", "beanie", null);
});
```

There are also cancellable events for placing, removing, equipping and unequipping, in [`api/event`](src/main/java/com/hibiscusmc/hmccmannequins/api/event).

## Building

With JDK 25 installed:

```sh
./gradlew build
```

The jar will be in `build/libs`.

## Support

Join our [Discord](https://discord.gg/pcm8kWrdNt) if you need help.
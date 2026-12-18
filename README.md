# TP Me Plz

<a href="https://fatlard1993.github.io/ender-index/mod/github/fatlard1993/tp-me-plz"><img src="https://fatlard1993.github.io/ender-index/badge.svg" alt="Listed on ender index" height="20"></a>

A small teleport menu on a key, in pictures: a dialog with a big item on every place and a face on every player, so somebody still learning to read can use it.

- **Home** is your bed: wherever the game would respawn you, so a respawn anchor counts too, and sleeping somewhere new moves it. You come out standing beside it, the way waking up does, and an anchor's charge is not spent. With no bed, or a bed that has been broken, pressing it says to sleep in one.
- **Spawn**, the world's.
- **Last death**, where [Dead Heads](https://github.com/fatlard1993/dead-heads) is installed and you have died.
- **Geode**, where [Amethyst Door](https://github.com/fatlard1993/amethyst-door) is installed: into your own geode as if through a door where you stand, so its door brings you back here. Only a geode you already have; one is had by going through an amethyst door.
- **Your own places**, as many as the server allows (9 by default). **New** saves where you are standing, then shows a grid of pictures to pick from (a door, a sapling, a pickaxe, a boat, a bell and more, with whatever you are holding first), and a name box you can skip, in which case the place is named after its picture. Each place has a small ✕ in its corner to delete it, which asks first, and a star in the other corner to share it.
- **Shared places.** A place is private until you share it: tap its empty star and it fills in, and every player now sees it in their menu, after their own, with your name on it, and can go there. It is on [Map++](https://github.com/fatlard1993/map-plus-plus)'s minimap as a pink banner and on [Web Map](https://github.com/fatlard1993/web-map) too, and your private places are on your own minimap as light blue banners, on nobody else's. A shared place is still yours: only you, and ops, can delete it or make it private again, by tapping its star. Shared places count toward how many you may have, and stay while you are away; one an op makes private while you are away is back among your own when you next join.
- **Every other player online**, with their face, and two ways to go: pressing their name asks to go to them, and the lead beside it asks them to come to you. Either way the other one decides (they say yes or no from chat, or from their own menu, where anyone asking shows at the top), and a request lapses after a minute. The picture says who travels: a pearl is you, a lead is them. With [Couch Controls](https://github.com/fatlard1993/couch-controls), a player on a controller is told which button opens the chat to answer it.

The menu keeps itself current while it is open: players coming and going, requests arriving and being answered. It is cut to your window: given the room it stands the places beside the people, and both lists scroll, so a full shelf of places and a full server of players fill it rather than running off the bottom of the screen.

![The menu: Home, Spawn, and saved places each pictured by what was in hand when it was saved](menu.png)

![The same menu with the shelf of places full](menu-full.png)

## Getting there

Every trip puts you down *near* where you asked rather than exactly on it. The spot you saved is kept whenever it still works (a place saved in a mine stays in the mine), but where it does not, the nearest spot that does is used instead: on ground that holds you (never brittle ice or frost-walker ice, which give way underfoot), clear of the wall or the lava that has grown over it since, and never inside somebody already standing there. Going to a player leaves you beside them rather than in them, and several people arriving at the same spot at once end up next to each other instead of in a pile. Where there is nothing safe within a few blocks you are still taken, and told to mind your step.

Some places have a door of their own, and a trip never walks past it: nobody teleports into a world whose mod holds your own things aside or keeps its edge shut, as that mod tells Pandorical. That is a [PvP Dimensions](https://github.com/fatlard1993/pvp-dimensions) arena, the [Learning Blocks](https://github.com/fatlard1993/learning-blocks) classroom, a [Minicraft](https://github.com/fatlard1993/minicraft) workshop (reached from a Miniature Bench) or dream, and any other world a mod registers the same way. A trip out of one (home, a place, spawn, your last death, or a yes to someone's ask) asks whether to leave it first: say Leave and go, and you leave by that world's own way, with your things handed back as they would be, and the trip goes on from there. Where the world will not let you go yet, or you are there without being on a visit, the trip is refused instead, naming the world and saying to leave it its own way first. Saving or changing a place, a trip to your geode, and bringing someone in stay refused there.

## Who has it

By default, only players an op has given it to, and ops. In a world of your own it is always yours, cheats or not. A teleport for everyone changes what a long walk means on a server, so that is the server's decision, and some servers give it to every player.

Answering a request needs none of this: anyone asked can say yes or no, from chat or with `/tpme accept` and `/tpme deny`.

Asking somebody to come to **you** is the one place this cuts the other way. A yes moves *them*, so it is their teleporting being used, and the ask is refused unless they have it. Otherwise anyone given the menu could ferry somebody who was not, and who has the menu would mean nothing.

## Opening it

**H** opens it. The key is **Teleport Menu**, under Pandorical in the controls, and on this mod's Keys tab in the mod menu, where it can be moved by pressing the key you want. H is put on once, for anyone who has not bound that slot to something else; moving or clearing it afterwards sticks.

There is a **Teleport** action menu too, with **All places** (the whole menu), **Home**, **Spawn**, **Last death**, **Geode** where Amethyst Door is installed, **Save place**, and **Ask** and **Bring** (picking who by face).

`/tpme` opens the same menu, and each button is also a word: `/tpme home`, `spawn`, `death`, `geode`, `place <name>` (yours, or one someone shared), `newplace [name]` (pictured by what is in your hand), `delplace <name>`, `share <name>`, `unshare <name>`, `ask <player>` (go to them), `bring <player>` (ask them to come to you), `accept <player>`, `deny <player>`. On a client without Pandorical, `/tpme` lists the same choices in chat as clickable words.

## For server owners

### Pandorical

Pandorical is required on the server. The menu of faces, the keybind that opens it, the Teleport action menu and the mod's page of the mod menu are all its. A client without Pandorical keeps every part of the mod that is words: `/tpme` and the requests it sends arrive as clickable text in chat.

### Configuration

Who has the menu:

- `/tpme grant <players>` and `/tpme revoke <players>` give and take it (ops).
- `access=everyone` in `config/tp-me-plz.properties`, or **Who has it** on the mod's page in the mod menu, gives it to every player.

`config/tp-me-plz.properties`:

| Setting | Default | |
|---|---|---|
| `access` | `granted` | `granted`: players given it with `/tpme grant`, and ops. `everyone`: every player. |
| `max_places` | `9` | How many places of their own each player can save, 0 to 30. |

Both are also on the mod's page of the mod menu, for ops. How long a request stands is one setting for every mod's requests, on Pandorical's page of the mod menu.

### Mods that do the same job

Essential Commands has its own teleport requests, homes and warps, and commands by the same names. Each is listed as a conflict in this mod's manifest, so the loader says so at startup.

### Development

Installing is in [DEVELOPMENT.md](DEVELOPMENT.md).

### License

MIT, see [LICENSE](LICENSE).

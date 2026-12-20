# TP Me Plz

<a href="https://fatlard1993.github.io/ender-index/mod/github/fatlard1993/tp-me-plz"><img src="https://fatlard1993.github.io/ender-index/badge.svg" alt="Get it on ender index"></a>

A small teleport menu on a key, in pictures: a dialog with a big item on every place and a face on every player, so somebody still learning to read can use it.

![The menu: Home, Spawn, and saved places each pictured by what was in hand when it was saved](screenshots/menu.jpg)

## What is in it

- **Home** is your bed: wherever the game would respawn you.
- **Spawn**, the world's, and **Last death** and **Geode** where [Dead Heads](https://github.com/fatlard1993/dead-heads) and [Amethyst Door](https://github.com/fatlard1993/amethyst-door) are installed.
- **Your own places**, as many as the server allows (9 by default), each pictured by an item you pick. A place is private until you share it, and then every player sees it in their menu, with your name on it.
- **Every other player online**, with their face: pressing their name asks to go to them, and the lead beside it asks them to come to you. Either way the other one decides.

**H** opens it, and `/tpme` opens the same menu. Every trip puts you down *near* where you asked rather than exactly on it, on ground that holds you. By default, only players an op has given it to, and ops, have it; in a world of your own it is always yours.

## Learn more

- [The menu](docs/menu.md): every button, showing or hiding the Geode and Last death tiles, saving and sharing places, asking and bringing players, the key, the Teleport action menu and the `/tpme` words.
- [Getting there](docs/getting-there.md): where a trip puts you down, and the worlds with a door of their own.
- [Who has it](docs/who-has-it.md): who may teleport, who may answer, and who may be brought.

## For server owners

### Pandorical

[Pandorical](https://github.com/fatlard1993/pandorical) is required on the server, with [Fabric API](https://modrinth.com/mod/fabric-api). The menu of faces, the keybind that opens it, the Teleport action menu and the mod's page of the mod menu are all its. A client without Pandorical keeps every part of the mod that is words: `/tpme` and the requests it sends arrive as clickable text in chat.

### Configuration

Who has the menu:

- `/tpme grant <players>` and `/tpme revoke <players>` give and take it (ops).
- `access=everyone` in `config/tp-me-plz.properties`, or **Who has it** on the mod's page in the mod menu, gives it to every player.

`config/tp-me-plz.properties`:

| Setting | Default | |
|---|---|---|
| `access` | `granted` | `granted`: players given it with `/tpme grant`, and ops. `everyone`: every player. |
| `max_places` | `9` | How many places of their own each player can save, 0 to 30. |
| `geode_button` | `on` | Whether the Geode tile shows for a player who has not chosen: `on`, `visited` (once they have a geode) or `off`. |
| `death_button` | `on` | Whether the Last death tile shows for a player who has not chosen: `on` or `off`. |

All four are also on the mod's page of the mod menu, for ops. How long a request stands is one setting for every mod's requests, on Pandorical's page of the mod menu.

### Mods that do the same job

Essential Commands has its own teleport requests, homes and warps, and commands by the same names. It is listed as a conflict in this mod's manifest, so the loader says so at startup.

### Development

Installing is in [DEVELOPMENT.md](DEVELOPMENT.md).

### License

MIT, see [LICENSE](LICENSE).

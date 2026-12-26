# The menu

- **Home** is your bed: wherever the game would respawn you, so a respawn anchor counts too, and sleeping somewhere new moves it. You come out standing beside it, the way waking up does, and an anchor's charge is not spent. With no bed, or a bed that has been broken, pressing it says to sleep in one.
- **Spawn**, the world's.
- **Last death**, where [Dead Heads](https://github.com/fatlard1993/dead-heads) is installed and you have died.
- **Geode**, where [Amethyst Door](https://github.com/fatlard1993/amethyst-door) is installed: into your own geode as if through a door where you stand, so its door brings you back here. Only a geode you already have; one is had by going through an amethyst door.
- **Your own places**, as many as the server allows (9 by default). **New** saves where you are standing, then shows a grid of pictures to pick from (a door, a sapling, a pickaxe, a boat, a bell and more), a **Use what I'm holding** button for anything else, and a name box you can skip, in which case the place is named after its picture. What you hold is pictured as it is, so a miniature or a player's head shows as itself; what is inside it or written in it is left out. Each place has a small ✕ in its corner to delete it, which asks first, a pencil under that to change its picture or name, and a star in the other corner to share it.
- **Shared places.** A place is private until you share it: tap its empty star and it fills in, and every player now sees it in their menu, after their own, with your name on it, and can go there. It is on [Map++](https://github.com/fatlard1993/map-plus-plus)'s minimap as a pink banner and on [Web Map](https://github.com/fatlard1993/web-map) too, and your private places are on your own minimap as light blue banners, on nobody else's. A shared place is still yours: only you, and ops, can delete it or make it private again, by tapping its star, and only you can change its picture or name. Shared places count toward how many you may have, and stay while you are away; one an op makes private while you are away is back among your own when you next join.
- **Every other player online**, with their face, and two ways to go: pressing their name asks to go to them, and the lead beside it asks them to come to you. Either way the other one decides (they say yes or no from chat, or from their own menu, where anyone asking shows at the top), and a request lapses after a minute. The picture says who travels: a pearl is you, a lead is them. With [Couch Controls](https://github.com/fatlard1993/couch-controls), a player on a controller is told which button opens the chat to answer it.

## Shown or hidden

Whether the **Geode** and **Last death** tiles show is a setting of each player's own, on this mod's page of the mod menu: **Shown**, **Hidden**, or **As the server has it**, which is where every player starts. The Geode tile has one more, **Once you have a geode**, which leaves it off until you have been through an amethyst door yourself. The Last death tile only ever shows when there is a death to go back to, whichever is chosen.

What the server has is an op's choice, on the same page (`geode_button` and `death_button` in `config/tp-me-plz.properties`), and it is Shown for both until an op changes it. Hiding a tile hides only the tile: `/tpme geode`, `/tpme death` and the Teleport action menu still go there.

The menu keeps itself current while it is open: players coming and going, requests arriving and being answered. It is cut to your window: given the room it stands the places beside the people, and both lists scroll, so a full shelf of places and a full server of players fill it rather than running off the bottom of the screen.

## Opening it

**H** opens it. The key is **Teleport Menu**, under Pandorical in the controls, and on this mod's Keys tab in the mod menu, where it can be moved by pressing the key you want. H is put on once, for anyone who has not bound that slot to something else; moving or clearing it afterwards sticks.

There is a **Teleport** action menu too, with **All places** (the whole menu), **Home**, **Spawn**, **Last death**, **Geode** where Amethyst Door is installed, **Save place**, and **Ask** and **Bring** (picking who by face).

`/tpme` opens the same menu, and each button is also a word: `/tpme home`, `spawn`, `death`, `geode`, `place <name>` (yours, or one someone shared), `newplace [name]` (pictured by what is in your hand), `delplace <name>`, `picture <name>` (pictures it by what is in your hand), `rename <name> <new name>` (with quotes around the first one if it has a space in it), `share <name>`, `unshare <name>`, `ask <player>` (go to them), `bring <player>` (ask them to come to you), `accept <player>`, `deny <player>`. On a client without Pandorical, `/tpme` lists the same choices in chat as clickable words.

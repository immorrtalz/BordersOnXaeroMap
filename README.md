<img src="https://github.com/immorrtalz/BordersOnXaeroMap/raw/promo/ReadmeHeader.png" alt="BordersOnXaeroMap"/>

[![Total Downloads on GitHub](https://img.shields.io/github/downloads/immorrtalz/BordersOnXaeroMap/total?label=total%20downloads%20on%20GitHub&color=blue)](https://github.com/immorrtalz/BordersOnXaeroMap/releases)
[![License](https://img.shields.io/badge/license-GPL%20v3-goldenrod)](https://www.gnu.org/licenses/gpl-3.0.html)

[![Available for](https://img.shields.io/badge/available%20for-NeoForge-orange)](https://modrinth.com/mod/bordersonxaeromap/versions)
[![Available for](https://img.shields.io/badge/currently-1.21.1%20only-red)](https://modrinth.com/mod/bordersonxaeromap/versions)

---

A simple addon for the [Xaero's World Map](https://modrinth.com/mod/xaeros-world-map), which adds *vector- (soon)* and chunk-based zones everyone could see on the map.

> ### IMPORTANT
> The mod is currently in **alpha**, so expect bugs and possibly crashes. Not everything is implemented yet - some things are marked with "*(soon)*".\
> Don't expect support for other Minecraft versions and mod loaders until it is somewhat finished for `1.21.1 NeoForge`. Feel free to ask for other MC versions and mod loaders on [GitHub](#-contacts) though - iI'll see where the mod is needed and give priority to that first.

> ### Effect on removal
> This mod is **safe to remove** - the data is being stored in a separate file.

<br>

<img src="https://github.com/immorrtalz/BordersOnXaeroMap/raw/promo/screenshots/1.jpg" alt="World map view"/>

<br>

## ✨ Features
- Integration with the **[Xaero's World Map](https://modrinth.com/mod/xaeros-world-map)**
- Toggle all zones visibility (locally)
- **Draw mode:** activate from a toolbar on the right. Click and hold LMB to start drawing a zone. Expand an existing zone by starting drawing from inside a zone. Starting on an empty area will create a new zone. RMB erases zones
- **Double-click a zone to edit** its name, *privacy (soon)*, *shape type (soon)* and colors. You can also delete a zone from that menu. Works when not in the **Draw mode**
- **Zone ownership:** each player can only interact with zones they own (zones created by them) and public zones. Once a zone becomes public, it cannot become private again
- Multiplayer support
- ***[Planned]*** Vector-shaped zones
- ***[Planned]*** Ability to merge zones

## 🔗 Dependencies
- [Xaero's World Map](https://modrinth.com/mod/xaeros-world-map) (<ins>client and server</ins> or <ins>singleplayer</ins>)

## 📫 Contacts
If you are experiencing any problems or have suggestions, feel free to open an issue on [GitHub](https://github.com/immorrtalz/BordersOnXaeroMap/issues).

## ⚖️ License
Except where otherwise stated, the content of this repository is provided under the [GNU GPLv3 license](https://www.gnu.org/licenses/gpl-3.0.html).

## ✨ AI use
This project is being created with manual labor, except for individual code pieces. Such code is marked with a comment on top of a file - see the [source code](https://github.com/immorrtalz/BordersOnXaeroMap) on GitHub.\
Currently, only the <ins>rendering</ins> and <ins>data saving</ins> scripts have some AI-generated parts, which have undergone my inspection and some edits. The rendering wasn't inspected for 100%, since it'll be changing a lot soon anyway.

---

Not associated with or approved by Mojang, Microsoft and/or [thexaero](https://modrinth.com/user/thexaero).

*P. S. The mod screenshots might have been done with my resourcepack on, so buttons and other UI elements might have non-vanilla look*
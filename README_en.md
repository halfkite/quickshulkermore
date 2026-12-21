# QuickShulkerMore

[简体中文](https://github.com/halfkite/quickshulkermore/blob/main/README.md) · [GitHub Releases](https://github.com/halfkite/quickshulkermore/releases)

QuickShulkerMore is an unofficial extension of [QuickShulker](https://github.com/MoRanpcy/quickshulker), adding Carpet AMS Addition large-container compatibility, quick workstations, and quick containers. The project follows the upstream MIT license.

**1.1.0** supports Fabric on 1.21 through 1.21.11 and 26.1 through 26.4.1, plus NeoForge on 26.3, 26.4 and 26.4.1. Each loader has one shared JAR for 26.4 and 26.4.1. Install only the JAR for your loader.

### AMS large bundles

With Carpet and Carpet AMS Addition installed on the Fabric server, run `/carpet largeBundle 9x3` or `/carpet largeBundle 9x6`, then reopen the bundle for 27 or 54 slots. Large bundles reject bundles and shulker boxes.

Switching to 27 slots preserves hidden rows. Switch back to 54 slots to retrieve those items. Setting the rule to `false` shows the regular bundle contents. The two modes store items separately and do not migrate them automatically. AMS integration tests cover Fabric. NeoForge builds work independently.

## Original features

- Press K or right-click to open the interface for an item in your hand or inventory. Built-in support includes crafting tables, stonecutters, shulker boxes, ender chests, anvils, and bundles.
- Right-click an item while dragging a container to store it; right-click an empty inventory slot to retrieve it. Hold right-click to store or retrieve multiple items.

## Added features

- Supports Carpet AMS Addition's 54-slot `largeShulkerBox` and `largeEnderChest`.
- Adds grindstones, smithing tables, cartography tables, and looms to quick-open workstations.
- Adds quick containers: chests, barrels, hoppers, droppers, dispensers, decorated pots, crafters, furnaces, brewing stands, copper chests, and shelves. Open them from your inventory using their actual slot layouts. Crafters support crafting and locking slots. Furnaces and brewing stands accept items but only operate when placed. This feature is enabled by default in Creative mode; set it to `true` to use it in Survival.
- Right-click a shulker box inside another container to open it. The server validates and protects the source item slot.

## Installation

- Put the JAR in the instance's `mods` folder.
- Clients can join a server running QuickShulkerMore without installing the mod. For the full quick-access feature set, install the same version of QuickShulkerMore on both client and server.
- Do not install the original QuickShulker and QuickShulkerMore together; they use the same internal mod ID.

## Project

- Upstream: [MoRanpcy/quickshulker](https://github.com/MoRanpcy/quickshulker)
- This project: [halfkite/quickshulkermore](https://github.com/halfkite/quickshulkermore)
- Downloads: [GitHub Releases](https://github.com/halfkite/quickshulkermore/releases)

Thanks to the original QuickShulker authors and contributors.

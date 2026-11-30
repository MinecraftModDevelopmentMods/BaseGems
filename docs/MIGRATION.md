# Upgrading Base Gems worlds to 1.16.5

Close the game and copy the whole save. Install the 1.16.5 versions of Base
Gems, OreSpawn and every other mod that owns blocks or items in the world.
Open the copy with Java 8 and Forge 36.2.34. Keep the original until you have
checked your builds and inventories.

For worlds from 1.10â€“1.12, first use released Base Gems 2.5.0.113021 on
Minecraft 1.13.2. Keep `basegems-legacy-registry.dat` with that world when
moving on through the supported intermediate versions, especially if some old chunks remain
unvisited. The 1.16 port retains the old block and item names, fluid and bucket
IDs, named block states and the legacy snapshot reader. Both old double-slab blocks and
ordinary slabs remain registered.

Use Optimize World or the server's `--forceUpgrade` option to convert every
region at once. Reopen the copy and check the places and inventories that
matter to you. OreSpawn keeps its world profile; gem rules retain their old
IDs, so upgrading does not create a second family of deposits.

Minecraft 1.16 gives walls separate low and tall connections. Base Gems
converts its older wall connections in chunks and saved item state tags,
keeping the wall post and waterlogging. Existing native 1.16 states stay as
they are. The rest of the gem block and item IDs carry over unchanged.

The focused test receipt records the copied world used for automated checks.
It does not replace a backup or manual acceptance of your own modpack.

On the first 1.15-to-1.16 load, Forge can report old vanilla registry entries
such as `minecraft:zombie_pigman` and villager memories. Those messages were
present in the automated upgrade fixture; none referred to Base Gems IDs.

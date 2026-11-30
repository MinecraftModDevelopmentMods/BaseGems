# Minecraft 1.16.5 port

The baseline is the exact local 1.15.2 source, including its later multipart
bars and non-occluding doors, trapdoors and bars. That source still shares
Git HEAD `87de48f` with the released 1.14.4 branch; its working tree was copied
and frozen separately rather than committed or discarded. The source checkout
and its worlds are preserved.

Forge 36.2.34, official 1.16.5 mappings and MCP config 20210115.111550 match
the sibling Base Metals target. The official MDK SHA-1 is
`a5dce2043017c05efd0faae15532a7e004aa9e1f`. Gradle uses Java 17, Mavenizer
Java 25, and compilation/game Java 8. The existing ForgeGradle 7/Gradle 9 build
is retained. Resource/data pack format is 6.

The build pins published OreSpawn 4.1.7.116051 and the optional Base Metals
3.1.2.116051 and Modern Metals 3.0.0.116051 companions by SHA-256.

Registry IDs, configuration keys, gem properties and the OreSpawn provider
policy carry over. OreSpawn owns generation and the dynamic biome/feature
integration. Base Gems supplies declarations through its public API, with
no native or fallback generator. Existing rule IDs and retrogen-off policy
are retained. Ore geometry keeps the 0.05 model-unit overlay and explicit UVs.

The port uses native recipe serializers, item/ingredient and packet APIs,
fluid states, MatrixStack GUI rendering and dimension RegistryKeys. Tool
requirements use the native correct-tool flag as well as the existing tiers.
Client model predicates are registered explicitly for the gem bows,
crossbows, shields and rods, using the corresponding vanilla predicates.
The save/coremod hooks target the 1.16 level-data codec and chunk upgrade
methods. Legacy sidecars remain available. Gem wall models use the new
none/low/tall connections; older chunk palettes and item state tags are
converted without changing native 1.16 states.

The local build, resource checks and native clients pass, both standalone and
with published Base Metals. The client checks cover 1,089 item models, all
33 ore overlays, 198 item animation predicates and all 5,280 states of the
gem doors, trapdoors and bars. Both clients create, save and reopen a world.
These automated checks leave the visual and gameplay acceptance to manual
testing.

Packaged server cases cover fresh generation, reopen, High and Low Fantasy,
disabled ruby and Base Metals integration. They exercise mining tiers, loot,
XP, trades, recipes, tag-based discovery, furnaces and dimension-correct
generation. A separate case upgrades a copy of the 1.15 fixture. Forge reports
the vanilla registry changes from that version, including zombie pigmen and
villager memories; the exact messages are retained and reviewed separately.
No Base Gems mappings are missing.

The save comparator handles both pre-1.16 contiguous block storage and
1.16's padded long storage. It compares the meaning of converted wall
connections rather than treating valid native state conversion as a loss.
After upgrade, save and reopen, all 20,703 gem blocks and 1,128 gem item
stacks in the copied fixture match. The 46 source-world files are unchanged.
This is the tested fixture, rather than a claim about every possible modpack.

References: [Forge's 1.16 porting guide](https://docs.minecraftforge.net/en/1.16.x/legacy/porting/),
[the linked 1.15-to-1.16 primer](https://gist.github.com/50ap5ud5/f4e70f0e8faeddcfde6b4b1df70f83b8),
[the Nether Update notes](https://www.minecraft.net/en-us/article/nether-update-java),
and the exact mapped Forge 36 classes.

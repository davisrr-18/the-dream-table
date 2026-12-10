# The Dream Table 1.6.3

In development for Minecraft 1.20.1, 1.21.1 and 1.21.11.

## Additions

- **Buy your farm's mobs.** A finished Iron, Chicken, Honey or Animal Farm now has buttons in My Builds to add the mobs it needs, in the amount you choose, straight to their places. Villagers cost 16 emeralds each (up to 24), zombies 32 rotten flesh (up to 4), chickens 8 eggs (up to 16), bees 8 poppies (up to 10), cows and sheep 16 wheat and pigs 16 carrots (up to 16). The Animal Farm takes one kind of animal at a time. Free in Creative, no refunds, and servers can turn it off with `add_farm_mobs_enabled`.
- **Dark theme for the table menu.** Added a Dark Theme option in Settings (off by default) that switches the table menu immediately to a dark palette taken from the table itself (slate, blueprint blue and brass) and saves with your client preferences.

## Fixes

- **Closing the menu.** Closing the Dream Table with Escape, or with Back on the first page, now also closes it on the server. Before, the server kept the menu open after your screen was gone.
- **Leaving a world with a hologram (Fabric).** The hologram is now released on the game's own thread when you leave a world or server, instead of during the disconnect notice from the network.
- **Hologram on Forge 1.21.1.** The hologram and area outlines no longer turn twice with the camera.
- **My Builds search.** The text you typed in the search is kept when you open one of your builds and come back with Back, so the list still shows the builds you were looking at.
- **Saved farms with missing mods.** Designs from removed mods or future versions are now kept as saved instead of turning unknown blocks into air on the next save.
- **Repair button in My Builds.** Clicking Repair no longer opens the Work page ahead of the server if the table is busy or the request is throttled.
- **Beds during Take Down and Discard.** Both halves of a bed are now removed together in the same tick, so you always get one bed back instead of losing or duplicating it.
- **Server protection for My Builds actions.** Repair, Take Down, and Forget requests are now rate-limited per player, and placement checks verify the table's chunk is loaded before reading it.
- **Discarding with a queued farm.** Discarding a build now lets the server update the menu and hologram, keeping the display in sync when the queue is empty or starts the same farm again.
- **Feedback box scrolling.** Scrolling with the mouse wheel over the Settings feedback box now scrolls the text box only when its text overflows, and scrolls the menu page otherwise.
- **Accurate block and plant material costs.** Double slabs, stacked candles, sea pickles, snow layers, pink petals (and wildflowers/leaf litter on 1.21.11), and turtle eggs now ask for and refund the real number of items instead of 1. Attached pumpkin/melon stems, kelp bodies, big dripleaf stems, cave/weeping/twisting vine bodies, and tall seagrass now charge their seed or plant item.
- **Entity costs and survival skipping.** Armor stands, item frames, glow item frames, paintings, end crystals, boats, and chest boats/rafts now cost their item. In Survival, entity steps without an item (other than table-placed minecart pairings) are skipped instead of spawning for free; Creative still spawns them.
- **Cauldrons, flower pots, and candle cakes.** Importing or capturing filled cauldrons, potted plants, or candle cakes now stores them as an empty cauldron, empty flower pot, or plain cake, so they charge their base item instead of being free or duplicating contents.
- **Running imported builds.** In-progress imported builds that contain any of those blocks or entities will report that the design changed and cannot be resumed from the old progress; discarding such a build leaves its blocks standing and returns only the unused materials.
- **Keep Loaded random ticks on 1.21.11.** Farms kept loaded on Minecraft 1.21.11 no longer receive a second round of random ticks from the mod when the game already random-ticks their chunks.
- **Bubble columns and water elevators.** Importing or capturing a build with bubble columns now keeps those cells as water sources, water sources that turn into bubble columns still count as the farm's blocks during building, Repair, and Take Down, and placed water over soul sand or magma blocks now forms bubble columns. Unfinished Iron Farm builds, and imported or captured designs with bubble columns, will report that the design changed; the built Iron Farm needs 4 more water buckets unless infinite water is nearby.
- **Filled cauldrons in built farms.** Cauldrons filled with water, lava, or powder snow now stay protected as part of the farm and are removed and refunded (as an empty cauldron) during Take Down.
- **Restoring a build onto a table with a queue.** When a kept build or aimed project from a broken table is restored into a table that only holds a build queue, any queued farm whose area overlaps the restored project is dropped so the restored build can resume.
- **Farm storage percentage on 1.21.1 and 1.21.11.** Empty chest and barrel slots now count toward storage capacity as 64 items instead of 99, so My Builds storage percentages match real chest capacity.
- **Unreadable server config file.** If `config/the_dream_table.properties` cannot be read or parsed on startup, the server uses default settings for that run without overwriting your file.
- **Map mode aim with placing off.** Map mode now still shows the aimed spot and outline even when placing is toggled off, matching left-click placement in the map.
- **Free block contents on import and capture.** Crops, nether wart, cocoa, and sweet berry bushes now import and capture at age 0 (pitcher crop upper halves that cannot exist at age 0 are dropped), cave vines lose their berries, beehives and bee nests reset to honey level 0, respawn anchors reset to 0 charges, and composters at level 7 or 8 drop to level 6 (levels 0-6 stay for redstone). Sugar cane, cactus, bamboo, and kelp/vine stems keep their age. Imported builds with any of these blocks will report that the design changed.
- **Two-tall plants.** The upper halves of all two-block plants (tall flowers, tall grass, large fern, tall seagrass, pitcher plant, small dripleaf) are now free and removed together with their lower half during Take Down and Discard, so they refund once and do not drop a second item. Imported builds with two-block plants will report that the design changed.
- **Face blocks.** Vines, glow lichen, sculk veins, and resin clumps (1.21.11) now cost and refund per attached face. Farms and builds from before this update paid one item per face block, so they refund one.
- **Legacy free blocks and Repair entity items.** In Survival, layouts saved before this update skip legacy free steps whose block now normalizes to another block or has its own item instead of placing them for free (Creative still places as saved). Repairing a farm with paid entities (such as armor stands, boats, and item frames) now lists their missing items beforehand.
- **Moved carts and boats during Repair.** Repairing a farm now counts carts, boats, and other paid entities that moved inside or just past the farm's footprint instead of asking for and spawning duplicates.
- **Two-tall plants during Repair.** When a two-block plant's lower spot holds another block that Repair keeps, the free upper half is no longer counted as missing.
- **Item frames and paintings.** Imported item frames, glow item frames, and paintings now keep their facing and painting art (without any framed items or custom tags), rotate and mirror with the build, and match correctly during Repair.
- **Chests, beds, and other block-entity blocks in the hologram.** Chests (including double chests), beds, signs, banners, heads, shulker boxes, and similar blocks now show their real translucent shape and orientation in the hologram instead of a plain cube of their particle texture.

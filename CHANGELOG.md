# The Dream Table 1.6.3

In development for Minecraft 1.20.1, 1.21.1 and 1.21.11.

## Fixes

- **Closing the menu.** Closing the Dream Table with Escape, or with Back on the first page, now also closes it on the server. Before, the server kept the menu open after your screen was gone.
- **Leaving a world with a hologram (Fabric).** The hologram is now released on the game's own thread when you leave a world or server, instead of during the disconnect notice from the network.
- **My Builds search.** The text you typed in the search is kept when you open one of your builds and come back with Back, so the list still shows the builds you were looking at.
- **Saved farms with missing mods.** Designs from removed mods or future versions are now kept as saved instead of turning unknown blocks into air on the next save.
- **Repair button in My Builds.** Clicking Repair no longer opens the Work page ahead of the server if the table is busy or the request is throttled.
- **Beds during Take Down and Discard.** Both halves of a bed are now removed together in the same tick, so you always get one bed back instead of losing or duplicating it.
- **Server protection for My Builds actions.** Repair, Take Down, and Forget requests are now rate-limited per player, and placement checks verify the table's chunk is loaded before reading it.
- **Discarding with a queued farm.** Discarding a build now lets the server update the menu and hologram, keeping the display in sync when the queue is empty or starts the same farm again.
- **Feedback box scrolling.** Scrolling with the mouse wheel over the Settings feedback box now scrolls the text box itself instead of the whole menu page.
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

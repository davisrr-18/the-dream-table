# The Dream Table 1.6.3

For Minecraft 1.20.1, 1.21.1 and 1.21.11.

## New

- **Farm Controls.** Finished Iron, Chicken, Honey and Animal Farms have a new page in My Builds:
  - **Buy the mobs** the farm needs, straight to their places. Villager: 16 emeralds (up to 24). Zombie: 32 rotten flesh (up to 4). Chicken: 8 eggs (up to 16). Bee: 8 poppies (up to 10). Cow or sheep: 16 wheat, pig: 16 carrots (up to 16, one kind per Animal Farm).
  - **Feed** cows, sheep, pigs and chickens to breed them (2 food per animal). In the Chicken Farm it stops at 16 chickens.
  - **Animal Farm identity.** Pick Cow, Sheep or Pig in Farm Controls to turn a finished Animal Farm into a Cow, Sheep or Pig Farm with that animal's face.
  - Free in Creative, no refunds. Servers can turn it off with `add_farm_mobs_enabled`.
- **Dark theme** for the table menu, in Settings.

## Fixes

- **Material costs are accurate.** Double slabs, candles, sea pickles, snow layers, vines, plants and similar blocks now cost and refund the real number of items.
- **No more free items.** Imported and captured builds no longer give filled cauldrons, potted plants, grown crops, honey or other contents for free, and entities such as armor stands, boats and item frames now cost their item.
- **Hologram.** Chests, beds, signs and similar blocks show their real shape. Fixed it turning twice on Forge 1.21.1.
- **Repair and Take Down.** Fixed beds, two-block plants, filled cauldrons, minecarts and boats being lost, duplicated or counted as missing.
- **Imported builds.** Item frames and paintings keep their facing and art, bubble columns work, and designs from removed mods are no longer erased.
- **Menu.** Closing it also closes it on the server, My Builds keeps your search, the feedback box scrolls properly, and Repair and Discard no longer show the wrong state.
- **Other.** Fixed storage percentages, double random ticks on kept-loaded farms (1.21.11), a map mode aim issue, restoring a build onto a table with a queue, an unreadable server config being overwritten, and added server limits to My Builds actions.

## Before updating

- Update the server and the players together.
- An unfinished build of an imported design, or of the Iron Farm, may say the design changed and need to be started again. The Iron Farm now needs 4 more water buckets unless there is infinite water nearby.

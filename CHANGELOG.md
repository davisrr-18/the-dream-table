# The Dream Table 1.6.3

In development for Minecraft 1.20.1, 1.21.1 and 1.21.11.

## Fixes

- **Closing the menu.** Closing the Dream Table with Escape, or with Back on the first page, now also closes it on the server. Before, the server kept the menu open after your screen was gone.
- **My Builds search.** The text you typed in the search is kept when you open one of your builds and come back with Back, so the list still shows the builds you were looking at.
- **Saved farms with missing mods.** Designs from removed mods or future versions are now kept as saved instead of turning unknown blocks into air on the next save.
- **Repair button in My Builds.** Clicking Repair no longer opens the Work page ahead of the server if the table is busy or the request is throttled.
- **Beds during Take Down and Discard.** Both halves of a bed are now removed together in the same tick, so you always get one bed back instead of losing or duplicating it.
- **Server protection for My Builds actions.** Repair, Take Down, and Forget requests are now rate-limited per player, and placement checks verify the table's chunk is loaded before reading it.
- **Discarding with a queued farm.** Discarding a build now lets the server update the menu and hologram, keeping the display in sync when the queue is empty or starts the same farm again.
- **Feedback box scrolling.** Scrolling with the mouse wheel over the Settings feedback box now scrolls the text box itself instead of the whole menu page.

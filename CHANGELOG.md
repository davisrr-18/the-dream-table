# The Dream Table 1.6.2

Release date: not released yet

An update for Minecraft 1.21.1.

## Changes

- **A new table.** The Dream Table is now a projection table with animated light and floating crystals, in its own textures. While you have no build chosen at a table, a block hologram floats over it; once you choose one, the miniature of your build takes its place. The table's outline and collision follow the new shape.
- **A living table.** The four crystals above the table float and turn slowly. The idle hologram cube turns and bobs with the crystal inside it, and a faint light mote now and then drifts up from the crystals (it follows the game's Particles setting).
- **New recipe.** Lapis lazuli on the top row and in the bottom corners, an amethyst shard in the center, and oak planks on its sides and below it. Tables you already have stay as they are.
- **New utility: Auto Smoker Smelter.** Like the other two smelters, but with six smokers, for cooking food twice as fast as furnaces. It is under Utilities.
- **New icons.** The build speeds use leather, iron and diamond boots.

### Menu

- **New icons.** The tabs and the home page have icons drawn for the menu (a hammer, a simple house with a wooden roof, a blueprint scroll, a camera, a numbered list, a question mark, three logs seen from the front and a little from the side, a checklist, an arrow; the home page's are 24 pixels, so its buttons are bigger and the icons sit at their left edge), and the Farms and Utilities cards show wheat and a carrot, and a piston and a redstone torch. The Current Project box shows the farm's mob (a chicken, a cow, a creeper, a zombie, an iron golem or a bee) or its item across the whole box, with the progress bar as wide and near the bottom of the box, and the header holds only the name in capitals. The version number sits in the bottom left corner.
- **Tabs and cards.** Each tab is as wide as its name needs, so "My Schematics" fits, and a card alone on its row of the Build or category pages spans both columns.
- **Fewer scrolls on wide screens.** The work page, My Schematics and a finished farm in My Builds put How It Works on its own line and pair their other buttons in two columns.
- **Current Project.** The card now also appears for imported schematics and shows the build's state and progress.
- **My Schematics.** A new Capture Area button starts a capture from the menu.
- **Settings.** The tab has a gray gear, its option cards and the build speed levels no longer carry icons (only farms do), the notes on its cards and on the delivery buttons are shorter so they fit instead of scrolling, and a new Hologram card picks Full, Outline Only or Aimed Block Only, the same choice as the Hologram key. It is now remembered between sessions.
- **Header.** The title and subtitle sit at the left edge of the header.
- **New Build home.** On a screen at least 576 by 340 GUI pixels (a 1080p screen at GUI scale 3 or smaller; the window grows up to 20% more where the screen has room), the first page of the Build tab is a home with a side menu (Build, My Builds, My Schematics, Capture Area, Build Queue, Settings), your current project and its progress, quick actions (How It Works, Materials, Requirements, Back), big Farms and Utilities cards and the head of your build queue. Farms opens a page beside the same side menu with every farm as a picture card (its mob or its item), a search box, All, Plant, Mob and Resource filters, six farms a page whose cards line up with the side menu, and small arrow buttons with the page number under them, and Build Queue (or View Queue) opens the queue on a page of its own. Every Back button in the menu now shares the same blue arrow icon. Smaller screens keep the plain first page.
- **New farm work page.** Choosing a farm on a screen with the Build home opens its page beside the same side menu, with its actions on the left, and on the right its status, a short description of what the farm makes and needs, the build button and a 3D model of the farm: it turns slowly until you drag it to turn it, scroll to zoom or right-drag to move it.

## Fixes

- The Auto Furnace Smelter and the Auto Blast Furnace Smelter have new designs that fix a problem found in testing. Smelters you already built keep their design; Repair and Take Down still work on them.
- Take Down and Discard now wait for the farm's entities to load before removing its minecarts, so a farm far from you no longer leaves a cart behind without giving it back.
- A table you just placed shows its hologram right away instead of after a short wait.
- My Builds no longer flashes "Looking for your farms..." when you click its tab: the list is asked for when the menu opens.
- Switching tabs no longer flashes the new page for one frame at the previous page's position.

## Good to know

- Worlds, finished farms, builds in progress and parked projects from 1.6.1 carry over to 1.6.2. A Furnace or Blast Furnace Smelter still being built when you update stops with "the farm changed": discard it and start it again.

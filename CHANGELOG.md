# The Dream Table 1.7.0

For Minecraft 1.20.1, 1.21.1 and 1.21.11.

## New

- **Up to 256 distinct materials.** Schematics and captured builds (such as detailed houses and bases) can now use up to 256 different material types instead of 54.
- **My Schematics upgrades:**
  - **Search** schematics and rejected files directly from the menu.
  - **Subfolders** up to three levels deep are now read in every schematic folder and keep their folder path in the list.
  - **Manage Captures** lets operators and world hosts rename or delete schematics saved in `config/the_dream_table/structures` directly in game (with two-click confirmation for deletion).
  - **Cross-world capture guide** added to How It Works and the Capture Area button explaining how to build in Creative, capture an area, and reuse it in any Survival world.
  - Servers can allow non-operator players to use Capture Area inside areas they can build in via `capture_area_for_all=true` in `config/the_dream_table.properties`.
- **Hologram fine positioning (Nudge).** After placing a hologram (and before starting the build), use the arrow keys (`↑ ↓ ← →`) to move it 1 block at a time horizontally relative to your view, and `Shift + ↑ / ↓` to move it up or down — both in world view and in Map Mode.
- **Material Swap Palettes & Presets.** Open **Palettes & Presets** from Materials to swap an entire wood, stone, glass or dyed color family in one click (such as Oak to Spruce, Stone Bricks to Deepslate Bricks, Glass to Stained Glass, or White to Blue), save up to 12 custom swap presets to reuse across builds and worlds, or **Reset All** swaps at once.
- **10 new built-in builds across Farms, Utilities and Buildings:**
  - **New Farms:** **Pumpkin & Melon Farm** (direct hoppers under mud and farmland, no minecart), **Kelp Farm** (6 kelp columns backed by waterlogged oak fences with top push water onto a direct hopper line), **Wool Farm** (6 isolated auto-shear stalls on grass blocks with stationary hopper minecarts), and **Moss & Bone Meal Farm** (zero water-bucket setup, 16-block two-sided double-pulse stone generators, 5 sticky-piston water gates and 2 composters with automatic dispenser refilling and net-positive output).
  - **New Utilities (Stations):** **Villager Trading Hall** (8 stalls with 8 distinct profession workstations), **Storage Room** (symmetric rainproof central storage hall with 24 stacked double chests, 9 barrels, crafting table and anvil), **Auto Potion Brewer** (with open 2×2 infinite water source and two visible cauldrons), **Enchanting Room** (full level-30 setup with anvil and grindstone), and **Super Composter** (4 parallel composters).
  - **New Category — Buildings (Houses & Bases):** **Starter House** (furnished early-game home with a watertight pitched roof).
- **Farm Controls v2:**
  - **Villager Trading Hall & Wool Farm controls:** buy villagers directly into empty stalls first, buy sheep into empty stalls, **Refill Shears** across all wool farm dispensers (prioritizing empty ones), and **Dye Flock** in any of the 16 colors.
  - **Smelter status & refueling:** open Controls on any Auto Furnace, Blast Furnace or Smoker Smelter to see active furnaces, fuel percentage and queued inputs, and refuel evenly from your inventory (dedicated solid fuels only: coal, charcoal, coal blocks, dried kelp blocks, blaze rods and bamboo) or Creative.
  - **My Builds summary & configurable Storage Alert:** My Builds now shows an at-a-glance summary of total, running, kept-loaded and needs-attention builds, and Settings adds a per-player **Storage Alert** threshold (`Off`, `75%`, `85%`, `90%`, `95%`, `100%`) that warns in My Builds and chat when chests reach your chosen fill level.
- **Multiplayer Co-op (Trusted Players):**
  - Manage trusted teammates from **Settings → Trusted Players** (one-click Trust for online players and Remove for trusted players) or via `/dreamtable trust add <player>`, `/dreamtable trust remove <player>` and `/dreamtable trust list` (usable by all players).
  - Trusted players bypass your **Protect My Farms** block-break and explosion protection, see your finished builds in **My Builds** (labeled with your name), can **Repair** them, use **Farm Controls** (buy/feed mobs, refill shears, dye sheep, refuel smelters), and click a **Co-op Delivery** card at your Dream Table to deliver materials into your active projects (resuming waiting builds automatically when you are online).
  - **Keep Loaded**, **Take Down**, **Forget**, **Return Items** and **Discard** remain strictly owner-only. Server owners can toggle co-op via `trusted_players_enabled` in `config/the_dream_table.properties` (default `true`).
- **Six new languages:** added complete translations for **Spanish** (`es_es`), **French** (`fr_fr`), **German** (`de_de`), **Simplified Chinese** (`zh_cn`), **Russian** (`ru_ru`) and **Japanese** (`ja_jp`), alongside English and Brazilian Portuguese.

## Before updating

- Update the server and the players together (network protocol updated for 1.7.0).
- Existing worlds, finished farms and builds in progress carry over from earlier versions.

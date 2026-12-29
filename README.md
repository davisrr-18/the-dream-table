# The Dream Table

**Pick a build. Place the hologram. Watch it build itself.**

The Dream Table is a block that builds for you, block by block, using real materials: vanilla farms, utility stations, survival houses and your own structures.

![How It Works](curseforge/gifs/how-it-works.gif)

**1. Craft** the table: lapis lazuli on the top row and in the bottom corners, an amethyst shard in the center, oak planks on its sides and below it.

**2. Choose** what to build in the menu.

**3. Place** the hologram: right-click the ground. **R** rotates, **M** mirrors, **G** opens a top-down map, and the arrow keys (`Shift + ↑/↓` for height) nudge a placed hologram one block at a time.

**4. Deliver** the materials, by hand, from your inventory or from nearby chests.

**5. Build.** If a material runs out, the table waits for it.

![Features](curseforge/gifs/features.gif)

**Farms:** ready-made automatic designs that produce crops, animal and mob drops and other resources for you.

**Utilities:** smelters and survival stations — Villager Trading Hall, Storage Room, Auto Potion Brewer, Enchanting Room and Super Composter.

**Buildings:** ready-to-live-in survival structures (Starter House) that pair with Material Swaps to match any biome.

**My Schematics:** build any structure from your `.nbt`, `.schem` and `.litematic` files (including subfolders, search, and up to 256 different materials).

**Capture Area:** save a piece of your world as a structure and reuse it in any world (operators and world hosts by default, or everyone with `capture_area_for_all=true`).

**Build queue:** line up to 8 builds and let them run one after another.

**My Builds:** see a live summary of your finished builds, configure your Storage Alert fill threshold, and track, repair, take down, protect or keep them loaded.

**Farm Controls:** buy mobs directly into empty stalls, feed animals to breed, turn an Animal Farm into a Cow, Sheep or Pig Farm, refill shears and dye sheep on Wool Farms, and monitor or refuel your Smelters.

**Your way:** swap individual materials or whole wood, stone, glass and color families, save swap presets, change the build speed, pause at any time, and pick a light or dark menu.

**Multiplayer & Co-op:** each player has their own project, even at the same table. Trust teammates in **Settings → Trusted Players** (or `/dreamtable trust`) to let them bypass Protect My Farms, view and repair your builds, use Farm Controls and deliver materials to your active builds, while keeping Take Down, Keep Loaded and item withdrawals owner-only (`trusted_players_enabled=true`).

![FAQ](curseforge/gifs/faq.gif)

### Is it free building?
No. In Survival you deliver every block. Creative needs no materials.

### Do I need it on the server too?
Yes. Install it on the client and the server, with the same version.

### Can I use my own builds?
Yes. Put the file in your `schematics` folder and open **My Schematics**. Limits: 16,384 blocks and 512 blocks per side.

### Will it destroy my base?
It clears plants, fluids and ordinary blocks inside the build area, without drops, so check the hologram first. Containers, spawners, redstone parts, rails and blocks holding data are never removed.

### Does it respect claims?
It respects spawn protection and claim mods that use the Fabric, NeoForge or Forge block events. Claim mods that use other hooks are not seen.

### Can I get my materials back?
Yes. **Discard** takes apart an unfinished build, and **Take Down** removes a finished build and returns its blocks. Builds made in Creative give no blocks back.

### Do farms and machines work while I am away?
**Keep Loaded** keeps them loaded while you play (3 per player by default). Mobs still only spawn near a player.

### Can I use it in a modpack?
Yes. The mod is under the MIT license.

### Which languages are supported?
English, Brazilian Portuguese, Spanish, French, German, Simplified Chinese, Russian and Japanese.

![Requirements](curseforge/gifs/requirements.gif)

| Minecraft | Loaders | Java |
| --- | --- | --- |
| 1.21.11 | Fabric, NeoForge, Forge | 21 |
| 1.21.1 | Fabric, NeoForge, Forge | 21 |
| 1.20.1 | Fabric, Forge | 17 |

Fabric also needs [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api).

---

Full gameplay, server config and build notes: [docs/guide.md](docs/guide.md).

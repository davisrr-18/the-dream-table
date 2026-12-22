---
paths:
  - "**/*.java"
---

# Code style

- Indent with tabs.
- Keep classes focused and around 250 lines or fewer. Split by responsibility before they grow.
- Comment only what the code can't show: rules, limits and reasons. No section dividers, and no comments that narrate the next line.
- Use full-word names.
- Shared drawing or logic goes in a helper, not in copies.
- Prefer small records for data that travels together, such as `NearbyContainers.Found`.
- Version blocks (Stonecutter): write the code for the active version (1.21.1) and wrap only what differs, at the smallest unit that compiles, in `//? if <1.21 {` ... `//?} else {` ... `//?}`; inactive code sits in a `/* ... */` comment opened on its first line and closed as `*///?}`. Conditions compare versions (`<1.21`, `>=1.21.11`, `1.21.1`). Never put a `//?` marker inside a `/* */` comment, never start a commented-out block with `?` (`/*?` is a Stonecutter statement), and never leave a branch whose whole content is one comment or only `//` lines: Stonecutter uncomments it; widen the block to the next line of code. When the same swap repeats (NBT getters, `Identifier`, world accessors), prefer one per-version helper such as `Nbts` over many blocks. Building all projects (`./gradlew build`) checks every branch.

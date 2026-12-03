# Task: the farm's work page in the home window (third screen of the new menu)

Branch `mc/1.21.1`, worktree `v1.21.1/`. Plan and review: Claude. Implementation: `agy` (Gemini 4 Hydrogen (Medium)).
State: implemented by `agy`, reviewed by Claude 2026-12-02 (diff, captures in `build/ui-preview/work-page/`, `./gradlew build`); waiting for the user's in-game yes. Not seen: the home page's small Back arrow (the harness shot the work page instead), large schematics in the picture.

## Before editing
Read `CLAUDE.md`, `.cursor/rules/` (`project-workflow`, `architecture`, `build-safety`, `code-style`, `ui-style`) and
the existing home window code: `screen/page/HomePage.java`, `HomeFarms.java`, `WorkPage.java`,
`screen/ui/layout/HomeLayout.java`, `screen/ui/HomeArt.java`, `screen/DreamTableScreen.java` (`layout()`, `page()`),
`client/FarmMiniature.java`, `client/FarmFaces.java`. Do not commit, push or publish. Do not touch `curseforge/`.
Reuse the logic of `WorkPage` (status, reasons, build, queue, discard with its second-click confirm): make its methods
package-visible or extract them; never copy the rules. Smallest diff that does the job.

## What the user asked (2026-12-02)
The page that opens when a farm card is clicked, drawn like the old preview 4 (`build/ui-preview/telas.png` in the main
checkout, "4. BUILD SCREEN"), inside the home window beside the same side menu (as the Farms page), with **the farm's
own 3D model turning slowly in the picture box** instead of the farm's icon. Approved differences from the preview:
1. The side menu stays on the left (Build selected).
2. No "Build" entry in the button list: the big button under the picture is the build action, with the label
   `WorkPage` gives it now (Build, Pause, Resume, Retry, Continue, Done...), primary look, enabled as now.
3. How It Works is in the list (shown only when the farm has a guide, as today).
4. Under the status, the first line of the farm's How It Works guide (from `FarmInfo`), wrapped to at most 2 lines,
   `HINT` color; nothing when the farm has no guide.
5. The status lines are today's `WorkPage` lines (state, progress and time left, "right-click the ground first",
   readiness, queue), not "All requirements are met".
Left out on purpose: Keep Loaded, Repair, Track, Favorite, compass (they belong to finished farms in My Builds).

## Layout (base size, every distance through `s()`; add methods to `HomeLayout`, next to the Farms ones)
- Title row: the Farms back button (`farmsBack()`, 16 px `MenuIcons.BACK`), then the farm's name with
  `HomeArt.title`, like the Farms page.
- Button list on the left of the content area: width `s(130)`, from `farmsFilter(0).y()` down to
  `item(ITEMS - 1).bottom()` (the Settings button's bottom), six slots with `s(6)` gaps: How It Works, Materials,
  Requirements, Add to Queue, Discard, Back. Drawn with `painter.buttonFrame` and the label left-aligned 8 px in;
  Discard keeps its destructive look and confirm text. A missing How It Works leaves its slot empty (no shifting).
- Right area: from the list's right + `s(10)` to the content's right edge.
  - Status at the top (`NAME`), the other status lines and the guide line under it (`HINT`), each fitted or wrapped to
    the area width; a progress bar (`HomeArt.bar`) under them while a build has started (total > 0 and not idle).
  - Big build button at the bottom, height `s(28)`, bottom at `item(ITEMS - 1).bottom()`, width the right area minus
    `s(24)`, centered.
  - Picture box (`HomeArt.well`) between the text and the button, `s(8)` apart from each.
- Back (title button and list Back): Farms page (`PAGE_FARMS`, `BUTTON_FARMS_OPEN`) for a farm in a farm category
  (not `SMELTERS`), the category page for smelters, My Schematics for an imported schematic (as `WorkPage` does now).
  Escape keeps its current behavior.
- Screens too small for the home window keep the old `WorkPage` exactly as it is.

## The turning model
- Template: `PageContext.template()`; parts: `FarmFaces.outside(template, "", UnaryOperator.identity())` (no swaps).
  Nothing (empty well) while the template is null or has no steps.
- Fit like `FarmMiniature.fit`: center on the template's bounds and scale so the whole farm fits the box at any angle
  (use the horizontal diagonal for width), with a small margin.
- Draw in the GUI with `context.getMatrices()`: translate to the box center and a Z that keeps it above the panel,
  scale by pixels per block with Y flipped, tilt about 25 degrees on X, turn on Y at about 20 degrees per second
  (`Util.getMeasuringTimeMs()`), then draw each part as `FarmMiniature.render` does (`draw` for quads with full light,
  `renderBlockAsEntity` for animated parts), into `context.getVertexConsumers()`, then `context.draw()`. Keep it
  inside the box with `context.enableScissor` / `disableScissor`. Check the 1.21.1 API names with `javap` on the
  yarn jar (`DrawContext`, `DiffuseLighting`) instead of guessing; set up GUI block lighting like vanilla item
  rendering so the blocks are not black, and restore the state afterwards.
- Move the shared part drawing out of `FarmMiniature` into one helper both use, rather than copying it.

## Wiring
`DreamTableScreen.layout()` and `page()`: `PAGE_WORK` uses the home window like `PAGE_SELECT` and `PAGE_FARMS`;
`HomePage.draw` draws the new `HomeWork` part when the page is `PAGE_WORK` (as it does `HomeFarms`); clicks and
keyboard regions go through the same `parts` mechanism. No search box on this page.

## Tests and checks
- `HomeLayoutTest`: the work page's parts stay inside the content area, beside the side menu and apart, at 100, 105
  and 120 percent; the list's last slot and the build button end at the Settings button's bottom; the picture box is at
  least `s(80)` tall.
- `./gradlew build` passes.
- Screenshots at 1920x1080 in the Fabric dev client under `gamescope --backend headless`, with a temporary harness
  (as before; `--quickPlaySingleplayer` on a copy of `fabric/run/saves/New World`, `ScreenshotRecorder`): the home page
  (to see the small Back arrow on its quick action), the Chicken Farm work page twice about one second apart (the model
  must have turned), the Crop Farm work page, and the Discard button after one click (confirm text). Save them in
  `build/ui-preview/work-page/`. Then remove the harness and the world copy and restore `fabric/run/options.txt`.
- `CHANGELOG.md` menu section: one sentence for the new farm page.

## Report
Changed files, commands with results, what was not verified.

## Not verified by this task
User's in-game test, pt_br, NeoForge, Forge, other GUI scales, large imported schematics in the picture.

## API reference (added 2026-12-02)
The 1.21.1 yarn signatures are already extracted in `build/api-ref/<class>.txt` (DrawContext, DiffuseLighting,
VertexConsumerProvider$Immediate, BlockRenderManager, RenderLayers, VertexConsumer, ScreenshotRecorder, Util). Read
those files; do not run `javap` on the Gradle cache. Any command with an absolute path outside this worktree is refused
by the headless safety check and ends the run.

## Round 2 (user, 2026-12-02, after `5c55555`)
Same rules as above (read `CLAUDE.md` and `.cursor/rules/`, no commit, no push, no `curseforge/`, relative paths only,
API signatures in `build/api-ref/`; extract more there is not possible for you, so ask in the report if one is missing).

1. **One way back**: the title arrow stays; the list's Back button goes away. The list keeps its top and bottom and
   splits the room among five slots (How It Works, Materials, Requirements, Add to Queue, Discard); How It Works still
   leaves an empty slot when the farm has no guide.
2. **The player moves the model with the mouse**, only inside the picture box:
   - left-drag turns it (horizontal drag = yaw, vertical drag = tilt, tilt clamped between 0 and 80 degrees);
   - the wheel zooms between 1x (whole farm fits, as now) and 8x;
   - right-drag moves the view sideways and up/down, clamped so the farm's center never leaves the box.
   The slow automatic turn runs until the player first drags or zooms; the view resets when the page or the farm
   changes. One short `HINT` line inside the box's bottom edge: "Drag to turn · Scroll to zoom · Right-drag to move"
   (new key, en_us and pt_br). A scroll over the box must not scroll anything else; elsewhere scrolling works as now.
   Route it cleanly: add what the page needs to `TablePage` (a scroll hook, and the mouse button on drag/press) and
   have `DreamTableScreen` call it before its own handling; old pages keep their behavior.
3. **Own descriptions**: a new key `farm.the_dream_table.<id>.description` for every built-in farm and utility
   (`FarmOptions.ALL`), in `en_us.json` and `pt_br.json`: 2 or 3 short sentences, at most about 220 characters: what
   it produces, how it works in plain words, and what the player must bring or do (mobs, water, staying near...).
   Take every fact from that farm's own `.info.how`, `.info.works`, `.info.output` and `.info.tips` texts in the same
   file; invent nothing. Natural English; natural Brazilian Portuguese in `pt_br.json`. The page shows this text
   (wrapped, at most 3 lines, `HINT`) instead of the guide's first line; imported schematics show none. Add a test
   that every farm in `FarmOptions.ALL` has the description key in both language files.
4. `HomeLayoutTest`: five list slots, still ending at the Settings button's bottom.

Checks: `./gradlew build` only. **No screenshots and no game client** (user, 2026-12-02: he takes them himself).
In the report, paste all 16 English descriptions.

Round 2 result: implemented by `agy` (no screenshots, user's decision), reviewed by Claude; descriptions checked against each farm's guide. Claude changed one constant itself (description lines 3 to 5: the texts are about 200 characters). Waiting for the user's in-game check.

# Task: Farms page adjustments (second page of the home window)

Branch `mc/1.21.1`, worktree `v1.21.1/`. Plan and review: Claude. Implementation: `agy` (Gemini 4 Hydrogen (Medium)).
State: implemented by `agy` and reviewed by Claude 2026-12-02 (diff, zoomed captures, `./gradlew build`); waiting for the user's in-game yes. Bee: the wings now rest on the body; the dotted white wing pixels are the vanilla texture. Captures in `build/ui-preview/farms-adjust/`.

## Before editing
Read `CLAUDE.md` of the project and `.cursor/rules/` (`project-workflow`, `architecture`, `build-safety`, `code-style`,
`ui-style`). Do not commit, push or publish. Do not touch `curseforge/` (it holds the user's uncommitted work) or any
Git state. Smallest diff that does the items below.

## Request (user, 2026-12-02)
1. **Farms back button wider**: `HomeLayout.farmsBack()` from 32x28 to 56x28 (base size), arrow centered.
2. **One back arrow everywhere**: every Back button of the menu shows the arrow of the home page's Back
   (`MenuIcons.BACK_LARGE`). Where the button is too short for 24 px (the text Back buttons of the other pages, all made
   through `PageContext.backButton` or `buttonAt("back", ...)`), add a 16 px `back` texture of the same arrow to
   `docs/tasks/2026-12-02-menu-icons/make_icons.py` and draw it left of the "Back" label. Never scale a texture.
3. **Bigger filter buttons, smaller farm cards**: `farmsFilter` height 22 to 28; the cards give up that room.
4. **Pager**: both buttons 52x28 (base) with the same back arrow, mirrored for "next" (a generated `forward` texture,
   same pixels flipped); the disabled one looks disabled. The page number is drawn at 2x text scale (whole scale only),
   centered between the buttons with room on both sides.
5. **Bee picture is broken**: the mobs of `MenuArt` are never added to the world, so `isOnGround()` is false and
   `BeeEntityModel.setAngles` poses a flying bee at age 0, rolling the wings into the body (checked with `javap` on the
   yarn 1.21.1 jar). Make the menu's mob stand (`setOnGround(true)`) in `MenuArt.create`. The same picture is used by the
   home page's Current Project box.

Keep the card pictures as they are otherwise (the user likes them).

## Acceptance
- `HomeLayoutTest`: farms parts stay inside the content area and apart at 100, 105 and 120 percent; each card still
  holds the name line and a 48 px item (height >= 71); new sizes asserted.
- `./gradlew build` passes.
- Screenshots at 1920x1080 of Farms pages 1 and 2 (Honey Farm visible) and of one old page with a Back button, taken
  with a temporary harness in the Fabric dev client under `gamescope --backend headless`
  (`--quickPlaySingleplayer` on a copy of `fabric/run/saves/New World`, `ScreenshotRecorder`). Remove the harness, the
  world copy and any change to `fabric/run/options.txt` afterwards; save the screenshots in
  `build/ui-preview/farms-adjust/` of this worktree.
- `CHANGELOG.md` menu section updated.

## Report
List changed files, the commands run with their results, and what was not verified.

## Not verified
User's in-game test, pt_br, NeoForge, Forge, other GUI scales.

## Round 2 (user, 2026-12-02, after `9f414ae`)
Same rules as above (read `CLAUDE.md` and `.cursor/rules/`, no commit, no push, no `curseforge/`, smallest diff).

1. **Cards down to the side menu's end**: the bottom of the second card row lines up with the bottom of the Settings
   side button (`home.item(HomeLayout.ITEMS - 1).bottom()`). Cards keep their 3x2 grid and gaps; they grow taller.
2. **Pager moves to the strip under the cards and shrinks**: buttons `s(36)` x `s(20)`, top at
   `item(ITEMS - 1).bottom() + s(4)`, so the bottom stays inside the content area (`panel.bottom - 6`). Centered under
   the cards, with the page number between them at **normal (1x) text size**, no matrix scaling.
3. **Smaller Farms back button**: `s(40)` x `s(22)`, vertically centered in the `s(28)` title row.
4. **Arrows look jagged**: `back_l` uses a head slope of 1.25 (`half = (x - 2) * 1.25`), which makes an uneven
   staircase. Redraw the arrow head with a slope of exactly 1 (a clean 45 degree edge) in `back_l` (24 px) and `back`
   (16 px), same colors and outline; `forward_l` and a new 16 px `forward` are their mirror images. Keep the 24 px one on
   the home page's quick action; the pager and the Farms back button use the **16 px** arrows (`MenuIcons.BACK`,
   new `MenuIcons.FORWARD`), centered in the button; dimmed when disabled as now.
5. `HomeLayoutTest`: update the size asserts; assert the last card's bottom equals the Settings button's bottom, the
   pager is below the cards and inside the content area, at 100, 105 and 120 percent. Keep card height >= 71.

Acceptance as above: `./gradlew build`; screenshots of Farms page 1 and 2 and the home page (quick action Back) at
1920x1080 into `build/ui-preview/farms-adjust/round2-*.png`, harness and world copy removed, `options.txt` restored.

Round 2 result: implemented by `agy`, reviewed by Claude (diff, zoomed captures, `./gradlew build`). Arrow heads now at 45 degrees; last card row ends at the Settings button. Waiting for the user's in-game yes.

## Round 3 (user, 2026-12-02): approved Farms page; same arrow on the home Back
The home page's quick action Back (`HomePage.drawActions`, action 3) draws `MenuIcons.BACK` (16 px) instead of
`BACK_LARGE`, centered in the 24 px icon slot (`x + ICON_INSET + 4`, vertically centered), so its label stays where the
other quick actions' labels are. Nothing else changes. `./gradlew build`; one 1920x1080 screenshot of the home page into
`build/ui-preview/farms-adjust/round3-home.png` (temporary harness removed, `options.txt` restored). No commit.

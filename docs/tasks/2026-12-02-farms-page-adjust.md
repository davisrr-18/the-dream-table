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

# The Dream Table

Minecraft mod (Fabric, NeoForge and Forge, Java 21) built around a table that previews and builds schematics and farms. Published on CurseForge. One source tree on `main` builds every Minecraft version (1.20.1, 1.21.1, 1.21.11) with Stonecutter.

Only what is specific to this project is written here; where it differs from the global rules, this file wins.

## Where the rules are

- `.claude/rules/` (code style, UI style, build safety) loads by itself when you open a matching Java file.
- `docs/architecture.md`: invariants by subsystem. It is long: search it for the classes you are changing and read those sections before editing.
- `docs/workflow.md`: build, tests, CI, `javap` lookup, versions, releases, changelog, test handoff. Read the section you need before building, testing or releasing.

Precedence: current user request, this file, the technical rules, project documentation. Never silently override a technical invariant: point out the conflict and resolve it within the approved scope. Update the rule when a durable invariant changes.

## Code

- After code changes: `./gradlew compileJava`, plus the tests `docs/workflow.md` requires. Full check: `./gradlew build`.
- For behavior changes, add or identify regression coverage before implementing when feasible.
- Preserve saved-world, networking, permissions and persistence compatibility.
- Read the actual code and the pinned Minecraft and loader artifacts instead of guessing APIs.
- Before changing anything, confirm the Git root, branch and worktree.
- Released features: the official CurseForge page and changelogs are the source of truth. Current implementation: the repository.
- In-game text, README, release notes, changelogs and code comments are in English.
- Do not hide unrelated failures or unexpected runtime errors. No unrelated dependencies or broad cosmetic refactors.

## Validation

The user tests in a Minecraft client only once, on the final release-ready build of an update. Intermediate milestones close on automated verification (`./gradlew build`, tests) and independent review; the user runs the dev dedicated-server smokes locally (CI also runs `server-smoke`). Each milestone adds its manual checks to the update's in-game checklist in the task record. Fixes found in that final pass follow the normal workflow. Report what was not tested in game: implementation complete is not release ready.

## Git and releases

- Commits and pushes are automatic (standing user authorization): after each finished and verified task, phase or milestone, commit all of its changes and push to `main`, without waiting to be asked. Never commit failing builds, secrets or unrelated user work.
- `main` holds the mod code for every version, `docs/`, `tools/` and the feedback Worker. GitHub and the local clone keep only `main`: no pull requests or feature branches on GitHub unless the user asks.
- Delete a task or subagent branch and worktree once its work is integrated and pushed (`git worktree remove`, never `--force` over uncommitted work). First confirm it has no commit without an equivalent on `main` or a tag (`git log --cherry-pick --right-only`), and tell the user what was deleted. Tags and releases are never deleted.
- Never force-push or rewrite published history. Apart from that cleanup, no destructive Git operations (`reset --hard`, `clean`, discarding changes); never discard, overwrite or reformat unrelated user work.
- `CHANGELOG.md` always describes the version in development: replace it when a version starts and update it in the same commit as every player-facing change (it is the text Davi posts on CurseForge).
- `gh release` only after every adjustment of the update is done and the user says they will post it on CurseForge: one release per update, tagged `v<version>`, with the jars of every Minecraft version (`docs/workflow.md`).
- Publishing and external artifact copies require an explicit user request. Ask before expanding product scope, deciding open user-facing questions, destructive actions or changes to external systems.

## Milestones and task records

- Relevant features and updates follow the `plan-update` skill with three milestones: explicit approval before the first, before each next one and before declaring the update complete.
- Multi-step, cross-package, high-risk or multi-session work keeps one record under `docs/tasks/` (`TEMPLATE.md`), with the milestone approval state. Read the active record before starting, check it against Git on resume, and checkpoint after each phase and before pauses.
- Each milestone (and large phase) runs in its own chat: after closing one, do not start the next; give a short resume phrase with a recommended model and effort.
- Default to three concurrent subagents; up to five only for independent units by subsystem with no shared files. Never more than three editing implementers. The reviewer does not run builds or tests.
- The user picks the session model and effort. If a problem exceeds them, say what to raise (up to `high`) and wait. Every final handoff says which model and effort fit and whether a lighter option would have been enough.

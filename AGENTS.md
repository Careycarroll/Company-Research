# AGENTS.md — working with Gym-Club-Idle

Instructions and invariants for any AI agent working on this repository.

---

## 1. Environment & Tooling

- **OS**: macOS (Apple Silicon), `zsh` shell.
- **GitHub CLI**: `gh` is installed and **already authenticated** (`Careycarroll`). Never run or emit `gh auth login`.
- **Android / Kotlin Toolchain**:
  - **JDK**: OpenJDK 21 (`JAVA_HOME="/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"`)
  - **Android SDK**: `android-35` (`/opt/homebrew/share/android-commandlinetools`, configured in gitignored `local.properties`)
  - **Build System**: Gradle 8.14.3 wrapper (`./gradlew`), Kotlin 2.1.20, AGP 8.9.1, Jetpack Compose BOM `2025.04.01`, `kotlinx-serialization-json`.

---

## 2. Architecture Invariants

See [docs/DESIGN.md](docs/DESIGN.md) for the full design and roadmap. Keep these layer boundaries strict:

1. **`domain/` (`com.careycarroll.gymclubidle.domain`) — Pure Kotlin, 100% unit-testable**
   - No Android framework (`android.*`, `androidx.*`) imports allowed in `domain/`.
   - Immutable `@Serializable` state (`GameState`) and pure functions (`GameEngine.tick`, `buyUpgrade`, `tapActiveRoom`, `selectRoom`, etc.).
   - `BigNum` handles all idle-scale currencies and production rates cleanly.
   - `GameConfig` holds immutable room and upgrade definitions.
2. **`data/` (`com.careycarroll.gymclubidle.data`) — Persistence**
   - JSON serialization of `GameState` saved periodically and on lifecycle pause.
3. **`ui/` (`com.careycarroll.gymclubidle.ui`) — Jetpack Compose + Material 3 + `Canvas`**
   - `GameViewModel` owns `StateFlow<GameState>`, the coroutine tick loop, and transient UI popups.
   - Top ~35–40%: `RoomStageCanvas` (animated lifter/room props, tap-to-rep, floating `+$` / `+Rep` popups).
   - Middle: Room switcher strip showing unlocked rooms and live `$/s`.
   - Bottom ~60%: Material 3 tabs (Upgrades, Gym Bros, Active Skills, Prestige/Cards, Club Analytics).

---

## 3. Verification Gates & Human-Executed Commands

**Do NOT run `./gradlew`, `git commit`, `git push`, or `gh` commands automatically** unless the user explicitly asks you to. To save tokens, the user runs verification, git, and `gh` commands manually in their terminal.

At the end of each implementation, provide a **single copy/pasteable `&&`-chained command block** for the user to run:

```bash
cd "$(git rev-parse --show-toplevel)" && \
  JAVA_HOME="/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home" ./gradlew testDebugUnitTest assembleDebug && \
  git add <changed-files> && \
  git commit -m "type(scope): summary" && \
  git push origin main
```

Never claim tests or builds pass unless you have been shown output from this command exiting `0`.

---

## 4. Git & GitHub Workflow

- **Commit messages**: Use conventional commits (`feat(domain): ...`, `fix(ui): ...`, `docs: ...`) and explain *why* when non-obvious.
- **Milestones & Issues**: Track non-trivial features via GitHub milestones and issues (`gh` CLI, idempotent creation, reference `Closes #N` in commit messages when applicable). Include any `gh` commands inside the single chained block for the user to run.
- **Keep `main` clean and green**: Never commit failing builds or leave unverified changes.

---

## 5. Command & Token Efficiency

- **One chained block per turn**: Combine all `gh`, `gradlew`, `git add`, `git commit`, and `git push` steps into a single `&&`-chained block so a failure stops the chain and you don't waste turns waiting on individual commands.
- **Idempotent `gh` commands**: All milestone/issue creation commands in the block must be safe to re-run.
- **Filter noisy output**: Keep Gradle and git output concise (`./gradlew ... --console=plain` or `| tail -n 30`) when asking the user to paste output back.

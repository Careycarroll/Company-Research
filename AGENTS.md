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

## 3. Verification Gates (Run Before Committing)

Every code change must pass unit tests and a debug APK build before committing:

```bash
JAVA_HOME="/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home" ./gradlew testDebugUnitTest assembleDebug
```

Never claim tests or builds pass unless you ran this command after your final edit and observed it exit `0`.

---

## 4. Git & GitHub Workflow

- **Commit messages**: Use conventional commits (`feat(domain): ...`, `fix(ui): ...`, `docs: ...`) and explain *why* when non-obvious.
- **Milestones & Issues**: Track non-trivial features via GitHub milestones and issues (`gh` CLI, idempotent creation, reference `Closes #N` in commit messages when applicable).
- **Keep `main` clean and green**: Never commit failing builds or leave unverified changes.

---

## 5. Command & Token Efficiency

- **Chain commands with `&&`**: Combine related shell, `git`, and `gh` operations into a single `&&`-chained command so failures stop the chain and you don't waste turns waiting on individual commands.
- **Batch `gh` operations**: Never run and read `gh` commands one by one across multiple turns. When creating/updating milestones, issues, or PRs, batch idempotent `gh` calls into one chained command (or give the user a single copy/pasteable block if manual sign-off is preferred).
- **Filter noisy output**: Keep Gradle and git output concise (`./gradlew ... --console=plain` or `| tail -n 30`) so verbose logs don't bloat context.
- **Run the verification gate once**: Finish all edits before running `./gradlew testDebugUnitTest assembleDebug` rather than re-running full builds after every intermediate file change.

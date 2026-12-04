# Gym Club Idle — Design & Architecture Notes

Captured from initial brainstorming and feasibility planning.

---

## 1. Core Concept (*Idle Obelisk Miner* Meets Gym Club)

Instead of mining ore nodes on numbered floors, the player trains and upgrades a multi-room athletic club **one active room at a time**:

- **Top (~35–40%): Room `Canvas` Stage** — Renders the currently selected room's props, animated lifters/members, unlocked Gym Bro helpers in fixed slots, and floating `+$` / `+Rep` / `+PR` popups.
- **Middle: Room Switcher Strip** — Quick-switch between unlocked rooms, each showing its live production rate (`$/s`, `Reps/s`). All rooms continue simulating in the background.
- **Bottom (~60%): Material 3 Tabs** — Upgrades, Gym Bros, Active Skills, Prestige/Cards, and Club Analytics.

---

## 2. Club Zones & Floors (13 Zones, Variable Floors = 40 Floors)

Following the *Idle Obelisk Miner* model, the club is organized into **13 Zones**, each containing **3–4 Floors** (40 Floors per Club Tier). Each Zone has its own **Zone Currency**, and floors transition between currencies with **80/20 → 50/50 → 20/80** (or `80/20 → 60/40 → 40/60 → 20/80` on 4-floor zones) drop weights all the way down:

1. **Locker Room** (*Towels*) — Check-In Desk, Main Lockers, Recovery Showers
2. **Bodyweight** (*Reps*) — Push-Ups Mat, Sit-Ups Corner, Pull-Up Rig
3. **Cardio Room** (*Sweat*) — Treadmills, Rowing Ergometers, Stair Climbers
4. **Cycle Studio** (*Watts*) — Warm-Up Spin, Hill Climb, Sprint Intervals
5. **Dumbbell Room** (*Grips*) — Curl Racks, Shoulder Press, Farmers Walk
6. **Bench Zone** (*Plates*) — Flat Bench, Incline Bench, Decline Bench
7. **Power Rack** (*Chalk*) — Back Squat Rack, Deadlift Platform, Overhead Press, Barbell Rows
8. **CrossFit** (*Grit*) — Box Jumps, Rope Climbs, Turf Sleds
9. **Yoga Studio** (*Focus*) — Mobility Flow, Breathwork, Core Balance
10. **Lap Pool** (*Laps*) — Freestyle Lane, Kickboard Drills, Endurance Sets
11. **Sauna** (*Steam*) — Cedar Benches, Hot Stones, Cold Plunge
12. **Tanning Room** (*Glow*) — Stand-Up Booth, UV Lay-Down Bed, Spray Tan Suite
13. **Posing Room** (*Gold*) — Mirror Wall, Stage Spotlights, Championship Stage

### Standalone Machines System *(Planned — Separate from Zones/Floors)*
- Independent commercial gym machines (*Leg Press*, *Lat Pulldown*, *Cable Crossover*, *Smith Machine*, *Pec Deck*) installed and upgraded with **Cash + Zone Currencies**.
- Operates outside the Zone/Floor ladder, generating passive Cash/s and club-wide stat multipliers.

---

## 3. Core Loop & Mechanics

- **Tap-to-Rep + Auto-Training:** Tapping the active station speeds up reps/sets; equipment upgrades and Gym Bros automate sets continuously.
- **Gym Bros (Drone-Style Helpers & Upgrades):**
  - Unlockable characters placed in fixed room slots (e.g., *Spotter Chad*, *Coach Barbell*, *Janitor Joe*, *Pool Lifeguard*, *Sauna Guru*, *Posing Pro*).
  - Each grants room speed/yield multipliers, auto-maintenance, or periodic hype popups (`"LIGHTWEIGHT!"`, `"+25% PR"`).
- **Active Skills (Bomb/Skill Equivalents):**
  - Cooldown abilities like *Pre-Workout Surge*, *Drop Set*, and *PR Hype* that burst through sets or multiply gains for a short window.
- **Currencies & Upgrades:**
  - **Cash (`$`):** Unlocks/levels Floors and hires Gym Bros (resets on Prestige).
  - **Zone Currencies (80/20 → 50/50 → 20/80 per Floor):** Power **Run Universal Upgrades** (resets on Prestige).
  - **Strength (`STR`):** Earned on Tier 1 Prestige; powers **Persistent Universal Upgrades** and **Gym Bro Stars** (kept across Prestiges).
  - **Trophy Shards:** Earned on Tier 2 World Promotion; permanent legacy multiplier (never resets).
  - **Supplements (Temp Boost Items):** Consumable drops (*Pre-Workout*, *Creatine*, *Electrolytes*) kept in inventory for temporary speed/cash/cooldown bursts.
- **Two-Tier Meta-Progression (Prestige + Club Tiers / Worlds):**
  - **Tier 1 Prestige — Training Block Reset:** Resets cash, room unlocks/levels, and standard upgrades to earn **PR Cards** (spent on permanent **Franchise Perks**). Keeps PR Cards, Franchise Perks, Gym Bro Stars, and current Club Tier.
  - **Tier 2 Prestige — Club Tiers (Worlds):** Promote to a bigger gym once the tier's valuation gate is met:
    1. **College Rec Center** (`1x` base)
    2. **Pro Training Facility** (`5x` base)
    3. **Metro Athletic Club** (`25x` base)
    4. **Apex Mega-Club** (`100x` base)
    World promotion resets Tier 1 PR Cards and Franchise Perks while awarding permanent **Trophy Shards** and keeping **Gym Bro Stars**.

---

## 4. Technical Foundation (Kotlin + Jetpack Compose)

### Why Kotlin + Compose `Canvas`
- **No pathfinding or tilemap engine needed:** Characters animate at fixed room coordinates (squatting at a rack, swimming laps back-and-forth in a pool lane, or straight-line `lerp` from door to station).
- **Battery-friendly frame rates:**
  - **Simulation (`GameEngine.tick`):** 4–10 ticks/sec (`delay(100L)`–`250L`) using real wall-clock `dt` (`System.currentTimeMillis()`).
  - **Sprite-sheet animations:** 6–12 FPS for authentic pixel-art motion.
  - **Progress bars & floating numbers:** 24–30 FPS (0 FPS when off-tab or backgrounded).
- **Offline Progress:** `dt = (now - state.lastTickMs) / 1000.0` → run `GameEngine.tick(state, dt)` on resume and show a *"Welcome Back"* summary.

### 3-Layer Architecture
1. **`domain/` (Pure Kotlin, 100% unit-testable)**
   - `BigNum` (mantissa + exponent) + formatter (`1.25 K`, `4.80 Qa`, `3.1e42`).
   - `GameConfig` / `RoomDef` / `UpgradeDef` / `GymBroDef` (immutable definitions).
   - `GameState` (`@Serializable` immutable data class).
   - `GameEngine` (`tick`, `buyUpgrade`, `recruitBro`, `triggerSkill`, `prestige`).
2. **`data/`**
   - Single-JSON `DataStore` (or single-row Room) save every ~5–10s and on `ON_PAUSE`.
3. **`ui/`**
   - `GameViewModel` (`StateFlow<GameState>`) + coroutine tick loop.
   - `RoomStageCanvas` + Material 3 shop/skill/card/analytics tabs.

---

## 5. Roadmap

- **M0 — Pure Kotlin Engine:** `BigNum`, `GameState`, `RoomDef`, `GameEngine.tick`, and JUnit economy-curve simulation tests.
- **M1 — Android Shell & First Room:** Compose app shell, Power Rack `Canvas` stage (animated squatter + floating `+Rep` popups), and basic upgrades.
- **M2 — Gym Bros & Active Skills:** Fixed helper slots on `Canvas`, speech bubbles, and cooldown skill bar.
- **M3 — Full 9-Room Club & Offline Gains:** Room switcher strip with live `$/s` badges, `DataStore` persistence, and offline earnings modal.
- **M4 — Prestige & Club Analytics:** Franchise reset, permanent PR Cards / Skill Tree, and revenue/utilization charts.

# ADR-002: Two-Tier Prestige and Persistent Gym Bros (Pets)

- **Status:** Accepted
- **Date:** 2026-12-04

---

## Context

An idle game needs a frequent reset loop that feels both **painful** (you lose your active run's floors, cash, and run upgrades) and **rewarding** (permanent power that makes the next climb noticeably faster), alongside a long-term World progression loop. Additionally, recruiting character helpers ("Gym Bros") for each of the 13 Zones should feel like collecting permanent Pets rather than repetitive chores every prestige.

---

## Decision

1. **One Gym Bro per Zone (13 Total, Persistent Like Pets):**
   - Each of the 13 Zones has one unique character.
   - Once recruited, `recruitedBros` and `broStars` **persist across Tier 1 Prestiges** (and across World Promotions).

| # | Zone | Character | Role | Hype Line | Speed / Yield Bonus |
| :---: | :--- | :--- | :--- | :--- | :---: |
| 1 | **Locker Room** | **Janitor Joe** | Locker Captain | `"FLOOR IS SPOTLESS!"` | `1.25x` / `1.50x` |
| 2 | **Bodyweight** | **Average Joe** | Bodyweight Regular | `"JUST SHOW UP!"` | `1.25x` / `1.60x` |
| 3 | **Cardio Room** | **Pace Setter Sam** | Cardio Pacer | `"NO DAYS OFF!"` | `1.30x` / `1.60x` |
| 4 | **Cycle Studio** | **Cadence Chloe** | Spin Lead | `"CRANK THE DIAL!"` | `1.30x` / `1.65x` |
| 5 | **Dumbbell Room** | **Pump Pete** | Dumbbell Coach | `"CHEST UP!"` | `1.30x` / `1.70x` |
| 6 | **Bench Zone** | **Spotter Sam** | Bench Specialist | `"ALL YOU BRO!"` | `1.35x` / `1.75x` |
| 7 | **Power Rack** | **Big Lift Larry** | PR Spotter | `"LIGHTWEIGHT BABY!"` | `1.35x` / `1.85x` |
| 8 | **CrossFit** | **WOD Maya** | CrossFit Coach | `"ONE MORE REP!"` | `1.40x` / `1.90x` |
| 9 | **Yoga Studio** | **Zen Zara** | Mobility Coach | `"BREATHE DEEP!"` | `1.40x` / `2.00x` |
| 10 | **Lap Pool** | **Lifeguard Leo** | Swim Coach | `"KEEP KICKING!"` | `1.40x` / `2.10x` |
| 11 | **Sauna** | **Steam Guru Gus** | Recovery Pro | `"SWEAT IT OUT!"` | `1.45x` / `2.20x` |
| 12 | **Tanning Room** | **Bronzer Bella** | Prep Specialist | `"STAGE READY!"` | `1.45x` / `2.30x` |
| 13 | **Posing Room** | **Posing Pro Victor** | Stage Legend | `"HIT THE POSE!"` | `1.50x` / `2.50x` |

2. **Tier 1 Prestige — Training Block Reset (`Strength / STR`):**
   - **Resets:** Cash, Floors (back to Floor 1), Zone Currencies, Run Universal Upgrades, and Active Skill cooldowns.
   - **Keeps:** `STR`, Persistent Universal Upgrades, Hired Gym Bros + Stars, Supplements, Trophy Shards, and Club Tier.
   - **Scalable `STR` Formula:** Scales off **both** `runCashEarned` and **highest floor reached** (`1.12^highestFloor`), so pushing deeper floors before resetting yields significantly more `STR`.

3. **Tier 2 Prestige — Club Tiers / Worlds (`Trophy Shards`):**
   - Tiers: *College Rec Center (`1x`)* → *Pro Training Facility (`5x`)* → *Metro Athletic Club (`25x`)* → *Apex Mega-Club (`100x`)*.
   - **Promotion Gate:** Requires reaching **Floor 40 (Championship Stage)** plus the Tier's **World Cash** gate *(future milestones may also gate on Machines completed or Bros recruited)*.
   - **Resets:** Everything from Tier 1 **plus** `STR` and Persistent Universal Upgrades.
   - **Keeps Forever:** `Trophy Shards`, Hired Gym Bros + Stars, and Supplements.

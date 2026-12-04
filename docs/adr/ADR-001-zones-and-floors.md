# ADR-001: Zones, Floors, and Weighted Currency Drops

- **Status:** Accepted
- **Date:** 2026-12-04

---

## Context

A flat list of 9 independent rooms with ad-hoc per-room upgrades causes early rooms to become obsolete once later rooms unlock, and mixes facility progression with meta-progression. Following the *Idle Obelisk Miner* (IOM) pattern, we want every unlocked area to remain relevant across an entire run and scale cleanly to 30+ floors per Club Tier.

---

## Decision

1. **Zones & Variable Floors:** The club is organized into **13 Zones**, each containing **3–4 Floors** (**40 Floors** total per Club Tier).
2. **Primary Facility Currency (`Cash`):** Every floor earns `Cash` (`$`), which unlocks new floors, levels up floors, hires Gym Bros, and gates World Promotion.
3. **Percentage-Weighted Zone Currencies:** Each Zone has one **Zone Currency**. Floors transition between the current Zone's currency and the next Zone's currency using:
   - **3-Floor Zones:** `80/20 → 50/50 → 20/80`
   - **4-Floor Zones:** `80/20 → 60/40 → 40/60 → 20/80`
   - *(Exceptions: Floor 1 is `100%` Towels; Floor 40 Championship Stage is `100%` Gold.)*
4. **Two-Layer Universal Upgrades:**
   - **Run Universal Upgrades** spend **Zone Currencies** and reset on Tier 1 Prestige.
   - **Persistent Universal Upgrades** (and Gym Bro Stars) spend **Strength (`STR`)** earned from Tier 1 Prestige and persist across Prestiges.
5. **Supplements as Temp Items:** Consumable boosts (*Pre-Workout*, *Creatine*, *Electrolytes*) are inventory items rather than currencies.

---

## Zone, Floor, Currency, and Drop Percentage Table

| Floor # | Zone | Floor Name | Zone Currency Mix |
| :---: | :--- | :--- | :--- |
| 1 | 1. Locker Room | Check-In Desk | **100% Towels** |
| 2 | 1. Locker Room | Main Lockers | **50% Towels / 50% Reps** |
| 3 | 1. Locker Room | Recovery Showers | **20% Towels / 80% Reps** |
| 4 | 2. Bodyweight | Push-Ups Mat | **80% Reps / 20% Sweat** |
| 5 | 2. Bodyweight | Sit-Ups Corner | **50% Reps / 50% Sweat** |
| 6 | 2. Bodyweight | Pull-Up Rig | **20% Reps / 80% Sweat** |
| 7 | 3. Cardio Room | Treadmills | **80% Sweat / 20% Watts** |
| 8 | 3. Cardio Room | Rowing Ergometers | **50% Sweat / 50% Watts** |
| 9 | 3. Cardio Room | Stair Climbers | **20% Sweat / 80% Watts** |
| 10 | 4. Cycle Studio | Warm-Up Spin | **80% Watts / 20% Grips** |
| 11 | 4. Cycle Studio | Hill Climb | **50% Watts / 50% Grips** |
| 12 | 4. Cycle Studio | Sprint Intervals | **20% Watts / 80% Grips** |
| 13 | 5. Dumbbell Room | Curl Racks | **80% Grips / 20% Plates** |
| 14 | 5. Dumbbell Room | Shoulder Press | **50% Grips / 50% Plates** |
| 15 | 5. Dumbbell Room | Farmers Walk | **20% Grips / 80% Plates** |
| 16 | 6. Bench Zone | Flat Bench | **80% Plates / 20% Chalk** |
| 17 | 6. Bench Zone | Incline Bench | **50% Plates / 50% Chalk** |
| 18 | 6. Bench Zone | Decline Bench | **20% Plates / 80% Chalk** |
| 19 | 7. Power Rack | Back Squat Rack | **80% Chalk / 20% Grit** |
| 20 | 7. Power Rack | Deadlift Platform | **60% Chalk / 40% Grit** |
| 21 | 7. Power Rack | Overhead Press | **40% Chalk / 60% Grit** |
| 22 | 7. Power Rack | Barbell Rows | **20% Chalk / 80% Grit** |
| 23 | 8. CrossFit | Box Jumps | **80% Grit / 20% Focus** |
| 24 | 8. CrossFit | Rope Climbs | **50% Grit / 50% Focus** |
| 25 | 8. CrossFit | Turf Sleds | **20% Grit / 80% Focus** |
| 26 | 9. Yoga Studio | Mobility Flow | **80% Focus / 20% Laps** |
| 27 | 9. Yoga Studio | Breathwork | **50% Focus / 50% Laps** |
| 28 | 9. Yoga Studio | Core Balance | **20% Focus / 80% Laps** |
| 29 | 10. Lap Pool | Freestyle Lane | **80% Laps / 20% Steam** |
| 30 | 10. Lap Pool | Kickboard Drills | **50% Laps / 50% Steam** |
| 31 | 10. Lap Pool | Endurance Sets | **20% Laps / 80% Steam** |
| 32 | 11. Sauna | Cedar Benches | **80% Steam / 20% Glow** |
| 33 | 11. Sauna | Hot Stones | **50% Steam / 50% Glow** |
| 34 | 11. Sauna | Cold Plunge | **20% Steam / 80% Glow** |
| 35 | 12. Tanning Room | Stand-Up Booth | **80% Glow / 20% Gold** |
| 36 | 12. Tanning Room | UV Lay-Down Bed | **50% Glow / 50% Gold** |
| 37 | 12. Tanning Room | Spray Tan Suite | **20% Glow / 80% Gold** |
| 38 | 13. Posing Room | Mirror Wall | **80% Gold / 20% Chalk** |
| 39 | 13. Posing Room | Stage Spotlights | **50% Gold / 50% Plates** |
| 40 | 13. Posing Room | Championship Stage | **100% Gold** |

---

## Consequences

- Early floors remain relevant throughout a run because their Zone Currencies feed **Run Universal Upgrades** (and future side systems such as standalone **Machines**).
- Adding new Zones or Floors is purely data-driven in `GameConfig.kt`.

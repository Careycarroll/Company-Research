# ADR-005: Machines (Independent Obelisk Boss Ladder)

- **Status:** Accepted
- **Date:** 2026-12-04

---

## Context

In *Idle Obelisk Miner* (IOM), the Obelisk is a boss system that scales steeply from tier to tier, giving players an active, long-term challenge to overcome using taps, skills, and account-wide upgrades. In **Gym Club Idle**, we want Machines (*Leg Press*, *Lat Pulldown*, *Cable Crossover*, *Smith Machine*, *Pec Deck*, etc.) to serve as this boss ladder without coupling them to World unlocks or Prestige resets.

---

## Decision

1. **Independent of Worlds & Prestige:**
   - Machine progress (`currentMachineRank`, cleared Machines) **never resets** on Tier 1 Prestige or World transitions.
   - Machines do **not** gate Zones or Worlds; they are a standalone challenge ladder.

2. **Steep Boss Scaling:**
   - Each Machine tier has **Load (HP)** and **Resistance (Armor)** that scale sharply from `N` to `N+1`, so clearing the next Machine is a meaningful multi-upgrade / multi-prestige milestone rather than an immediate jump.
   - Players challenge the active Machine using **Tap-to-Rep**, **Active Skills**, **Supplements**, and **Gym Bro** power.

3. **Permanent Rewards:**
   - Clearing a Machine tier grants permanent account-wide rewards: a passive club stat boost (e.g., `+25%` Club Cash, `+30%` Tap Power, `+20%` Zone Currency Yield, `+15%` Floor Speed, `+15%` Cooldown Speed), **Trophy Shards**, and a future random % chance to unlock that Machine's **Trophy**.

---

## Machine Ladder & Estimated Difficulty (25 Tiers)

| # | Machine | Est. Stage | Load (HP) | Armor | Permanent Reward |
| :---: | :--- | :---: | :---: | :---: | :--- |
| 1 | **Leg Press** | Early W1 | 450 | 8 | +25% Club Cash (+2 Shards) |
| 2 | **Lat Pulldown** | Early W1 | 1.40 K | 23 | +30% Tap Power (+2 Shards) |
| 3 | **Chest Press** | Early W1 | 4.32 K | 69 | +20% Zone Drops (+3 Shards) |
| 4 | **Seated Cable Row** | Early W1 | 13.41 K | 205 | +15% Floor Speed (+3 Shards) |
| 5 | **Leg Extension** | Early W1 | 41.56 K | 605 | +15% Cooldown Speed (+4 Shards) |
| 6 | **Lying Leg Curl** | Mid W1 | 128.83 K | 1.79 K | +25% Club Cash (+4 Shards) |
| 7 | **Shoulder Press** | Mid W1 | 399.38 K | 5.27 K | +30% Tap Power (+5 Shards) |
| 8 | **Cable Crossover** | Mid W1 | 1.24 M | 15.55 K | +20% Zone Drops (+5 Shards) |
| 9 | **Smith Machine** | Mid W1 | 3.84 M | 45.88 K | +15% Floor Speed (+6 Shards) |
| 10 | **Pec Deck** | Mid W1 | 11.90 M | 135.36 K | +15% Cooldown Speed (+6 Shards) |
| 11 | **Preacher Curl** | Late W1 | 36.88 M | 399.31 K | +25% Club Cash (+7 Shards) |
| 12 | **Tricep Dip Machine** | Late W1 | 114.34 M | 1.18 M | +30% Tap Power (+7 Shards) |
| 13 | **Hack Squat** | Late W1 | 354.45 M | 3.47 M | +20% Zone Drops (+8 Shards) |
| 14 | **T-Bar Row** | Late W1 | 1.10 B | 10.25 M | +15% Floor Speed (+8 Shards) |
| 15 | **Standing Calf Raise** | Late W1 | 3.41 B | 30.24 M | +15% Cooldown Speed (+9 Shards) |
| 16 | **Ab Crunch Machine** | World 2 | 10.56 B | 89.21 M | +25% Club Cash (+9 Shards) |
| 17 | **Hip Thrust Machine** | World 2 | 32.73 B | 263.17 M | +30% Tap Power (+10 Shards) |
| 18 | **Reverse Hyper** | World 2 | 101.48 B | 776.36 M | +20% Zone Drops (+10 Shards) |
| 19 | **Belt Squat** | World 2 | 314.57 B | 2.29 B | +15% Floor Speed (+11 Shards) |
| 20 | **Pendulum Squat** | World 2 | 975.18 B | 6.76 B | +15% Cooldown Speed (+11 Shards) |
| 21 | **Viking Press** | World 3 | 3.02 T | 19.93 B | +25% Club Cash (+12 Shards) |
| 22 | **Iso-Lateral Chest** | World 3 | 9.37 T | 58.80 B | +30% Tap Power (+12 Shards) |
| 23 | **Iso-Lateral Row** | World 3 | 29.05 T | 173.45 B | +20% Zone Drops (+13 Shards) |
| 24 | **Olympic Monolift** | World 3 | 90.06 T | 511.68 B | +15% Floor Speed (+13 Shards) |
| 25 | **Titan Apex Rig** | World 3 | 279.19 T | 1.51 T | +25% Club Cash (+14 Shards) |

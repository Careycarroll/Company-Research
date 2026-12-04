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
   - Clearing a Machine tier grants permanent account-wide rewards: a passive club stat boost (e.g., `+20%` Club Cash, `+15%` Tap Power, `+15%` Zone Currency Yield), **Trophy Shards** / **Supplements**, and a random % chance to unlock that Machine's **Trophy**.

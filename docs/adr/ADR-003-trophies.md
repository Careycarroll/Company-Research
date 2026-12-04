# ADR-003: Collectible Trophies (IOM Cards Equivalent)

- **Status:** Proposed
- **Date:** 2026-12-04

---

## Context

In *Idle Obelisk Miner* (IOM), Cards are permanent collectibles tied to individual ores, bars, prestige, and actions—each unlocked via a small random percent chance when performing that specific activity. We want the same long-tail collection thrill in **Gym Club Idle** using **Trophies**.

---

## Decision

1. **Action-Linked Collectible Trophies:**
   - **Zone Trophies (13):** Small random % drop chance on cycle completion in each Zone (e.g., *Towels Trophy*, *Reps Trophy*, *Chalk Trophy*, ..., *Gold Trophy*).
   - **Action Trophies:**
     - *Tap-to-Rep Trophy* (random % chance on tapping the stage)
     - *Active Skill Trophy* (random % chance when triggering an Active Skill)
     - *Supplement Trophy* (random % chance when consuming a Supplement)
     - *Prestige Trophy* (random % chance when performing a Tier 1 Prestige)
     - *Machine Trophies* (future: random % chance per standalone Machine)

2. **Permanent Effects & Gilding:**
   - Trophies **never reset** across Tier 1 Prestiges or Tier 2 World Promotions.
   - Each unlocked Trophy grants a permanent buff to its corresponding Zone or action (e.g., `+15%` Zone Cash / Currency Yield, `+20%` Tap Power, `+10%` `STR` Gain).
   - **Trophy Shards** (earned from World Promotion) can gild unlocked Trophies to higher tiers (Bronze → Silver → Gold → Championship) to multiply their bonus.

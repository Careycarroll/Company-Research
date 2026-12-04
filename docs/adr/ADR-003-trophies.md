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
   - **Base Ownership:** Unlocking a Trophy grants a small baseline boost to its Zone earnings or corresponding action (e.g., `+10%` Zone Cash or `+10%` action yield).
   - **Gilding (with Trophy Shards):** Gilding an unlocked Trophy grants an additional bonus—either upgrading the baseline multiplier (e.g., `2x` / `3x`) or adding a secondary perk (e.g., `+5%` Zone Currency Yield, `+5%` PR Rep Chance, or `+5%` Cooldown Speed).

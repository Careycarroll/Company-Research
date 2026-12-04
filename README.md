# Gym Club Idle

An Android idle/incremental game inspired by *Idle Obelisk Miner* — instead of mining ores floor-by-floor, you train, upgrade equipment, and recruit Gym Bros room-by-room across a full athletic club.

## Concept Summary
- **Single-Room Stage (`Canvas`) + Menu Switching:** One active room rendered at the top (~35–40% of screen) with Material 3 upgrades, Gym Bros, skills, and stats below (~60%). All unlocked rooms continue earning in the background.
- **Rooms:** Locker/Bathroom, Cardio Room, Cycle Room, Dumbbell Room, Heavy Lift (Power Racks), Yoga Room, Pool, Sauna, and Posing Room.
- **Stack:** Kotlin + Jetpack Compose + Material 3 + `Canvas` (no heavy game engine or pathfinding needed).

See [docs/DESIGN.md](docs/DESIGN.md) for the full design notes, architecture, and roadmap.

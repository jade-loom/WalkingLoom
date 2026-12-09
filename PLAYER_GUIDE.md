# The Walking Loom player guide

The Walking Loom lets you turn a walk into a key. Record a route with a spool, weave it into a banner, then mount that banner on a lock. Anyone who walks the banner’s route from the lock’s starting square can trigger a redstone pulse. Pair the lock to a Route Door to build a secret entrance, or use the pulse to run a puzzle, light a lamp, or unfold a bridge.

This guide covers **v1.7.5** for **Minecraft Java Edition 1.21.11**.

[Install](#install) · [Weave your first key](#weave-your-first-key) · [Bound Route Locks](#bound-route-locks) · [Doors and bridges](#doors-bridges-and-reversed-routes) · [Recipes](#survival-recipes) · [The Last Shuttle](#the-last-shuttle) · [Troubleshooting](#troubleshooting)

## Install

1. Set up a Minecraft **1.21.11** profile with **Fabric Loader 0.20.1 or later**.
2. Put the **Walking Loom** JAR and **Fabric API 0.141.7+1.21.11 or later for Minecraft 1.21.11** in that profile’s `mods` folder. Keep one version of The Walking Loom in the folder.
3. Run the profile with **Java 21**. For multiplayer, install the mod and Fabric API on the server and every client.

The mod works in your own Survival and Creative worlds. The optional escape-room world has its own download and setup instructions below. [Walking Loom release](https://github.com/jade-loom/WalkingLoom/releases/tag/v1.7.5) · [Fabric installer](https://fabricmc.net/use/installer/) · [Fabric API for 1.21.11](https://modrinth.com/mod/fabric-api/version/0.141.7%2B1.21.11)

## Weave your first key

Gather a **Route Spool**, a **plain vanilla banner** of any color, a **vanilla loom or Shuttle Loom**, and a **Route Lock**. Use the regular Route Lock for the first build. [Survival recipes](#survival-recipes)

1. **Start recording.** Stand on a full block. Hold the empty Route Spool and right-click into the air. Choose a starting square with space to walk.
2. **Walk and save.** Move one block at a time for **4–64 steps**. Each step moves north, south, east, or west, and can rise or drop by one block. Let your feet settle on each full block. Right-click the spool in the air again to save. Sneak-right-click in the air to clear a route or cancel a recording.
3. **Weave.** Hold the recorded spool in your main hand and the plain banner in your offhand. Sneak-right-click a loom. The new **Route Banner** keeps the banner’s color. Weaving uses one plain banner and empties the spool so you can record again. Check above the loom if your inventory was full.
4. **Mount the key.** Place the Route Lock with its marked face pointing toward an open starting square. Hold the woven banner and sneak-right-click the **top** of the lock. A banner placed directly above a lock can show where to walk in the world.
5. **Preview the route.** Right-click the cloth with an empty hand to open its map. Use **Previous**, **Next**, **Play**, and **Pause** to review individual steps. The map rotates to match the mounted lock. The floor preview lasts **100 game ticks**, about five seconds from opening the map, so close the viewer promptly if you want to see it.
6. **Walk to unlock.** Stand on the square immediately **in front of the marked face**. With an empty hand, right-click the lock and walk the banner’s steps from that square. You have about **two minutes** to complete the attempt. If you miss a step, return to the start and right-click the lock to try again.

For a first build, face south when placing the lock so its marked face points north. Record **east, east, north, north** from any open starting square. Mount the banner, stand on the square immediately north of the lock, and walk those same four steps. The lock should light up and send a **40-tick pulse**, about two seconds. A redstone lamp next to the lock makes the result easy to see.

### Reading the route map

| Mark | Meaning |
| --- | --- |
| Cyan diamond or cyan floor marker | Start on the square in front of the lock |
| Gold arrows along the floor | Follow the directions in order |
| Green marker | Step up one full block |
| Coral marker | Step down one full block |
| Gold finish marker | The final square |

The floor preview shows the route stored on the mounted banner. If a Bound Route Lock rejects that banner, you can still read its map and see the floor preview. The Tension Lens tells you whether the key qualifies. The lock’s separate attempt timer begins when you activate the lock. [Bound Route Locks](#bound-route-locks)

## Bound Route Locks

A **Route Lock** accepts any woven banner mounted above it. A **Bound Route Lock** remembers a reference pattern and accepts a mounted banner only if it matches that reference by **at least 80%**. The banner’s color is cosmetic.

1. Mount the reference banner above an **unpaired Bound Route Lock**.
2. Sneak-right-click the lock empty-handed to pair it. The lock remembers that route after you take the banner off. Breaking and replacing the paired lock preserves its reference in the dropped item. Use a fresh, unpaired lock to set a different reference.
3. Replace the mounted banner with the key you want to test. Right-click the Bound Route Lock with a **Tension Lens** to see the match score.
4. If the key passes, activate the lock and walk the route on the **mounted banner** exactly. The 80% tolerance applies while choosing the key. Every step still counts when you walk it.

The score compares the sequences of moves, including climbs and drops. Each extra, missing, or different step counts as one change, and the longer route sets the total. For two five-step routes, one change gives **4 out of 5 (80%)**, which passes. Two changes give **3 out of 5 (60%)**, which fails.

## Doors, bridges, and reversed routes

### Pair a Route Door

1. Place the **Route Door** within **64 blocks** of a regular or Bound Route Lock in the **same dimension**.
2. Hold a **Tension Lens** in your main hand. Sneak-right-click the lock, then sneak-right-click either half of the door. Pair doors in a building game mode such as Survival or Creative.
3. Complete the selected lock’s route. The Route Door opens while that lock is pulsing. Use the lens again to pair it to another lock.

A lock outputs redstone at strength **15** for **10 game ticks per step** of the route you completed. A four-step route gives about **2 seconds** at 20 ticks per second. A twelve-step route gives about **6 seconds**. Route Doors listen to their selected lock directly. Levers, pressure plates, and ordinary redstone signals do not open them. For a redstone-powered door, use an ordinary iron door wired to the lock.

### Power a Loom Bridge

Place **Loom Bridge** blocks where you want a crossing. Supply redstone power to each block. A powered block extends into a full, solid walking surface, and it folds away when power stops. Use a lever to test the crossing before wiring it to a route lock. Keep it powered for the whole time anyone needs to stand on or cross it.

### Reverse a Route Banner

Right-click a **placed Route Banner** with a **Reverse Bobbin**. The old finish becomes the new start of the recorded sequence, with the steps and height changes reversed. If the banner is mounted on a lock, start your attempt from the square in front of the lock as usual. Open the banner map again to see the new sequence. The reversed route may need a different track, and a Bound Route Lock still checks the reversed banner against its original reference.

## Tools and workshop blocks

Hover over an item or block in your inventory for a usage note. The spool, banner, Bound Route Lock, and Tension Lens show additional details about their current state.

| Item or block | What you can do with it |
| --- | --- |
| **Route Spool** and **Route Banner** | Record a walk with the spool, then weave the walk into a banner key. |
| **Route Lock** and **Bound Route Lock** | Trigger redstone by walking a key’s route. Bind a reference to the Bound Route Lock to control which keys it accepts. |
| **Tension Lens** and **Route Door** | Inspect a Bound Route Lock’s score and pair either type of lock to a dedicated door. |
| **Reverse Bobbin** and **Loom Bridge** | Reverse a banner’s route and make a redstone-controlled walking surface. |
| **Shuttle Loom** | Weave route keys with the spool and offhand banner, or right-click normally to open the standard banner-pattern interface. |
| **Brass Plaque** | Name a blank plaque in an anvil before placing it. Right-click the placed plaque to read the inscription in a larger view. |
| **Bobbin Lamp**, **Yarn Rack**, and **Woven Panel** | Add animated lighting, yarn shelves, and patterned panels to a workshop. |
| **Route Start Tile** and **Cap Socket** | Mark the start of a walk or the place where a stone cap belongs. The tiles help players see where to stand or build. |
| **Warp Board**, **Twill Wall**, and **Selvedge Wall** | Build with wood grain, teal woven patterns, and purple stitched trim. |
| **Shuttle Parquet**, **Dyework Tile**, and **Loom Rib** | Lay patterned floors and frame them with dark wood and brass beams. |
| **Linen Plaster**, **Indigo Plaster**, and **Madder Plaster** | Use cream, teal, or dusty rose walls and ceilings. |
| **Keeper’s Journal**, **Iona’s Shuttle**, **Selvedge Shears**, and **Shuttle Seal** | Follow room objectives, weave Adventure Mode keys, swap banners, and track cleared rooms in The Last Shuttle. |

## Survival recipes

Use a crafting table for the two shaped recipes. A dot marks an empty slot.

| Route Spool | Route Lock |
| --- | --- |
| `. T .` | `I R I` |
| `T S T` | `R C R` |
| `. T .` | `I I I` |

**T** is string, **S** is a stick, **I** is an iron ingot, **R** is redstone dust, and **C** is cobblestone. [Route tools and redstone recipe illustrations](docs/images/crafting-route-tools.png)

Place the following ingredients in any arrangement. Each listed ingredient takes one slot.

| Output | Ingredients | Makes |
| --- | --- | ---: |
| Bound Route Lock | Route Lock + amethyst shard | 1 |
| Route Door | Iron door + copper ingot + redstone dust | 1 |
| Tension Lens | Spyglass + copper ingot | 1 |
| Reverse Bobbin | Route Spool + amethyst shard | 1 |
| Loom Bridge | Spruce planks + copper ingot + redstone dust | 1 |
| Shuttle Loom | Loom + copper ingot + cyan wool | 1 |
| Brass Plaque | Wooden sign + copper ingot | 1 |
| Bobbin Lamp | Lantern + copper ingot + string | 1 |
| Yarn Rack | Stick + cyan wool + orange wool | 1 |
| Route Start Tile | Copper ingot + cyan terracotta | 1 |
| Cap Socket | Copper ingot + gold ingot | 1 |
| Woven Panel | Copper ingot + cyan wool | 4 |
| Warp Board | Oak planks + string | 4 |
| Twill Wall | Cyan wool + copper ingot + string | 4 |
| Selvedge Wall | Purple wool + copper ingot | 4 |
| Shuttle Parquet | Spruce planks + orange dye | 4 |
| Dyework Tile | Terracotta + cyan dye | 4 |
| Loom Rib | Dark oak planks + copper ingot | 4 |
| Linen Plaster | Calcite + white dye | 4 |
| Indigo Plaster | Calcite + cyan dye | 4 |
| Madder Plaster | Calcite + pink dye | 4 |

Make Route Banners at a loom by weaving a recorded route. The campaign supplies its special tools as you play. [Workshop recipe illustrations](docs/images/crafting-workshop.png) · [Mill material recipe illustrations](docs/images/crafting-mill-materials-v1.7.5.png)

## The Last Shuttle

**The Last Shuttle** is an optional eight-room Adventure Mode escape map set in Iona’s mill. Three hands-on practice stations teach the basic tools before the campaign moves on to elevation changes, repairs, a bridge, a reversed route, and a timed relay.

1. Install the mod from the same GitHub release as the map.
2. Download the world ZIP and extract the folder that contains `level.dat` into your Fabric profile’s `saves` folder.
3. Launch Minecraft, select **Singleplayer**, and open the world. Start with the map guides and the Keeper’s Journal in Iona’s workshop. [Download The Last Shuttle for v1.7.5](https://github.com/jade-loom/WalkingLoom/releases/download/v1.7.5/the-last-shuttle-1.7.5.zip)

Entering a different room or practice station replaces your inventory with that area’s supplies and keeps the **Keeper’s Journal** in the first hotbar slot. Read the journal for a short objective. Choose **Hints** to reveal a nudge after **30 seconds**, a more specific clue after **75 seconds**, or a walkthrough after **150 seconds** in that room. Your timer pauses when you leave and resumes when you return. Each practice station has its own timer.

- Use **Iona’s Shuttle** like a Route Spool. It weaves a banner that you can place on a Bound Route Lock in Adventure Mode.
- Use the supplied **Selvedge Shears** to remove a marked banner when the puzzle needs a different key.
- Place a **stone cap** on a marked **Cap Socket** to restore a step. Use the supplied **cap chisel** to recover a placed cap for reuse.
- A linked **Shuttle Seal** lights up when you solve its lock. Watch for your next room kit when crossing the gate.

## Troubleshooting

| What you see | What to check |
| --- | --- |
| The spool refuses to start or reports an invalid step. | Start on a full solid block. Walk one horizontal block at a time with at most one block of height change. Use full blocks for the track and land on each step. Start a fresh recording after an invalid move. |
| The loom does not weave a key. | Use the saved spool in your main hand, a plain vanilla banner in your offhand, and sneak-right-click the loom. Check above the loom if your inventory was full. |
| The floor marks disappeared before I could follow them. | Open the mounted banner again, then close the map right away. The five-second timer starts when the map opens. You can still attempt the route after the marks fade. |
| The lock asks me to start in front of the marked face. | Stand on the full-block square directly in front of the lock’s marked side. Right-click the lock empty-handed, then take the first step from there. |
| The Bound Route Lock shows a path but refuses the key. | Check the score with the Tension Lens. Pair an unpaired lock first, or mount a banner whose route matches the reference by at least 80%. |
| The lock lights but the Route Door stays shut. | Pair the door again with the Tension Lens. Check that you selected the correct lock within 64 blocks in the same dimension, then complete a fresh attempt. |
| I entered a room and my items changed. | The Last Shuttle supplies the tools for each room automatically. Use the Keeper’s Journal to see the current objective and any available hints. |
| Minecraft reports a missing dependency or mismatched version. | Check Java 21, Minecraft 1.21.11, Fabric Loader 0.20.1 or later, and Fabric API for 1.21.11. Use the same mod build on the server and clients. |

If you still get stuck, include your mod version, Minecraft version, and what you tried when reporting the issue. [Walking Loom issues](https://github.com/jade-loom/WalkingLoom/issues)


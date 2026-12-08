# The Walking Loom

The Walking Loom lets you record a walk, weave its route into a banner, and use that banner as the key to a redstone lock. The route includes each climb and descent. You can recreate the terrain wherever you want to install the lock.

See the [changelog](CHANGELOG.md) for version history. Each release has its own mod JAR and a separate, compatible **The Last Shuttle** world ZIP.

## Install

Use **Minecraft Java Edition 1.21.11**, **Java 21**, **Fabric Loader 0.20.1**, and **Fabric API 0.141.7+1.21.11**. These are the versions used for the build and game tests.

1. Create a Fabric profile for Minecraft 1.21.11. For multiplayer, set up a Fabric 1.21.11 server too. [Fabric installer](https://fabricmc.net/use/installer/)
2. Put the release's `walkingloom-<version>.jar` and the matching Fabric API JAR in the profile's `mods` folder. The default on Windows is `%APPDATA%\.minecraft\mods`. On a dedicated server, put both JARs in the server's `mods` folder and in every player's client profile. [Fabric API 0.141.7+1.21.11](https://modrinth.com/mod/fabric-api/version/0.141.7%2B1.21.11)
3. Launch the Fabric profile or start the Fabric server.

## Survival recipes

Use a crafting table. A dot marks an empty slot.

| Output | Top row | Middle row | Bottom row | Ingredients |
| --- | --- | --- | --- | --- |
| Route Spool | `. T .` | `T S T` | `. T .` | T = string, S = stick |
| Route Lock | `I R I` | `R C R` | `I I I` | I = iron ingot, R = redstone dust, C = cobblestone |

Craft a Bound Route Lock by putting a regular Route Lock and an amethyst shard anywhere in the crafting grid.

## Controls

1. **Record.** Stand on a full block and right-click with an empty Route Spool. Walk 4–64 steps, then right-click with that spool to save. Move one horizontal block at a time, optionally going up or down by one block. Stay within 16 blocks on either horizontal axis and 8 blocks vertically from the start. You can jump onto an adjacent full-block ledge. Sneak-right-click with the spool to clear a recording.
2. **Weave.** Hold the recorded spool in your main hand and a plain vanilla banner of any dye color in your offhand. Sneak-right-click a vanilla loom. This uses one banner and empties the spool. If your inventory is full, the woven banner drops at the loom. Right-click a loom normally to open its usual menu.
3. **Install.** Place the Route Lock with the marked face toward you. Sneak-right-click its top with the Route Banner to place the banner directly above it. You can break the banner in survival and collect it for reuse.
4. **Read.** Right-click the banner to watch the route light up on a north-up map. Each square represents one block. The cyan diamond marks the starting square and the gold square marks the finish. Green marks a one-block climb and coral marks a one-block drop. Use **Previous** and **Next** to inspect individual steps, including crossings and retraced tiles. For a banner directly above a Route Lock, close the map to see the marked tiles in the world. The marks expire 100 game ticks after you click the banner, including time spent in the map. The arrows point to the next tile and a diamond marks the finish.
5. **Unlock.** The viewer shows the attached lock next to the start and rotates the route to match its facing. Stand in the starting square at the lock's Y level, right-click the lock, and walk the route within two minutes. The lock supplies redstone strength 15 for 10 game ticks per recorded move, or 2–32 seconds at the normal tick rate.

## Bound Route Lock

Place a woven banner above the purple lock, then sneak-right-click the lock with empty hands to pair the banner's route. Pairing is permanent and stays with the lock if you break and move it.

Any woven banner placed above it can act as a key if its recording is at least 80% similar to the reference. The lock compares moves in order, including their direction and height. Changing, adding, or removing one move out of five meets the threshold. Right-click the lock from the starting square and walk the route on the accepted banner as recorded.

## Build a ledge puzzle

1. On a flat full-block floor, build a ledge one block high. From your chosen recording origin, its near tile should be two blocks east and one block north. Extend the ledge one more block north.
2. Start the spool. Walk east twice. Jump north onto the ledge, then walk north once more along its top. Finish the spool and weave a banner.
3. Put a north-facing lock in a different area, with the banner above it. Run redstone dust from the lock to an iron door. Stand on the square immediately north of the marked face and right-click the lock.
4. Walk east twice and north twice on the flat floor. The door stays shut. Place full blocks on the two northward tiles to recreate the ledge. Return to the start, right-click the lock again, and repeat the route with the jump onto the third tile. The door opens for the pulse.

## Replace the placeholder artwork

The project ships with seven original 16 × 16 PNGs. The spool has a transparent background. Both locks use an opaque metal case and reuse their unpowered block models in the inventory.

| Path from the project root | Dimensions | Artwork |
| --- | --- | --- |
| `src/main/resources/assets/walkingloom/textures/item/route_spool.png` | 16 × 16 | Wooden spool wound with teal thread |
| `src/main/resources/assets/walkingloom/textures/block/route_lock_front.png` | 16 × 16 | Copper-edged face with a brass starting-square marker |
| `src/main/resources/assets/walkingloom/textures/block/route_lock_front_powered.png` | 16 × 16 | Front face lit in mint and gold during the pulse |
| `src/main/resources/assets/walkingloom/textures/block/route_lock_side.png` | 16 × 16 | Metal housing, side plate, and rivets |
| `src/main/resources/assets/walkingloom/textures/block/route_lock_top.png` | 16 × 16 | Recessed plate for the horizontal faces |
| `src/main/resources/assets/walkingloom/textures/block/bound_route_lock_front.png` | 16 × 16 | Amethyst-trimmed face with a keyhole |
| `src/main/resources/assets/walkingloom/textures/block/bound_route_lock_front_powered.png` | 16 × 16 | Amethyst keyhole lit during the pulse |

Replace the PNGs at the paths above and run `.\gradlew.bat build` on Windows or `sh ./gradlew build` on macOS and Linux. Use a Java 21 JDK for builds. The wrapper downloads the pinned Gradle version and writes the rebuilt mod to `build/libs/walkingloom-1.4.0.jar`. The loom and banner cloth use vanilla assets. The client draws stitches from the saved coordinates at render time.

## Development checks

- `.\gradlew.bat build` compiles the Java 21 project, runs the route validation, rotation, matching, and codec tests, and remaps the release JAR.
- `.\gradlew.bat runGameTest` launches Fabric's headless test server and checks weaving, door wiring, pulse timing, rotation, rejected attempts, banner recovery, and multiplayer session isolation.
- `.\gradlew.bat runClientGameTest` launches a separate Minecraft client and test save. It exercises movement inputs, banner synchronization, the viewer, and reopening the world. Screenshots are written under `build/run/clientGameTest/screenshots/`.
- Add `-PwatchLoom` to the client test command for a slower walkthrough with captions in Minecraft chat.
- Add `-PisolatedClientTest` to test in `build/run/isolatedClientGameTest/` while keeping the existing playground save.
- After the client test finishes, `.\gradlew.bat runPuzzleClient` opens its saved puzzle for hands-on play.

## Creative lock test world

Run `.\gradlew.bat runLockTestWorld` to open the saved **Walking Loom Lock Test** world. Both locks are wired to iron doors and have woven banners above them. The purple lock is already paired and has the lime 80% banner installed.

Each wall guide is a 256 × 256 panel assembled from four Minecraft maps. Hotbar slots **1–3** contain the single-map copies. Slots **4–6** hold the reference banner, the 80% lime banner, and the 60% red banner. The two cyan tiles mark the starting squares.

You can also open the [interactive lock guide](docs/lock-guide.html) in a browser.

Run `.\gradlew.bat runClientGameTest -PcreateLockTestWorld` to generate a fresh copy. The generator keeps existing saves in `run/lockTestWorld/saves/`. To upgrade an older guide wall, close that world and run `.\gradlew.bat runLockTestWorld -PupgradeLockTestMaps`.

## Route Doors

Craft a **Route Door** from an iron door, copper ingot, and redstone dust. Craft the **Tension Lens** from a spyglass and copper ingot. Both recipes are shapeless.

Sneak-right-click a Route Lock or Bound Route Lock with the lens, then sneak-right-click either half of the door. The door listens to that lock within 64 blocks in the same dimension. It opens for the lock’s route pulse and ignores ordinary redstone signals. Use the lens again to pair a different lock.

## The Last Shuttle

Run `.\gradlew.bat runEscapeRooms` to enter **The Last Shuttle**, a five-room Adventure-mode campaign set in Iona’s workshop. Right-click the Keeper’s Journal from your hotbar to read the current entry and reveal optional hints. Each solved room lights a Shuttle Seal and advances the journal. The paired Route Doors stay open once their room is solved.

Iona’s Shuttle can weave banners that fit the workshop locks in Adventure mode. The Selvedge Shears can lift a mounted key so you can swap it. Right-click a bound lock or its mounted banner with the Tension Lens to read its match percentage and the 80% threshold.

For a downloaded world, extract its folder into the Fabric profile’s `saves` directory and open it from Singleplayer. Use the mod JAR from the same release.

Run `.\gradlew.bat runClientGameTest -PcreateEscapeRooms` to generate and playtest a fresh save. The saves are in `run/escapeRooms/saves/`.

# The Walking Loom

Record a walk, weave it into a banner, and use that banner as the key to a redstone lock. Your route can turn, climb, or drop, and the banner shows exactly where to walk.

**Minecraft Java Edition 1.21.11 · Fabric · Java 21**

[Download the mod v1.7.0](https://github.com/jade-loom/WalkingLoom/releases/download/v1.7.0/walkingloom-1.7.0.jar) · [Download The Last Shuttle](https://github.com/jade-loom/WalkingLoom/releases/download/v1.7.0/the-last-shuttle-1.7.0.zip) · [All releases](https://github.com/jade-loom/WalkingLoom/releases)

![A route map, a woven banner, and the two locks illustrate recording a route, weaving a key, and opening a lock.](docs/images/walking-loom.png)

## Install

1. Set up a Minecraft **1.21.11** profile with **Fabric Loader 0.20.1 or later**. [Fabric installer](https://fabricmc.net/use/installer/)
2. Put the **Walking Loom** JAR and **Fabric API** in the profile’s `mods` folder. For multiplayer, install both on the server and each client. [Fabric API for 1.21.11](https://modrinth.com/mod/fabric-api/version/0.141.7%2B1.21.11)
3. Launch the Fabric profile with **Java 21**.

## Survival recipes

[![Crafting guide for five items. For the Route Spool, put a stick in the center and string on each of its four sides. The Route Lock rows are iron–redstone–iron, redstone–cobblestone–redstone, and three iron ingots. The Bound Route Lock uses a Route Lock and an amethyst shard. The Route Door uses an iron door, a copper ingot, and redstone dust. The Tension Lens uses a spyglass and a copper ingot. The last three recipes are shapeless.](docs/images/survival-recipes-minecraft-1.21.11.png)](docs/images/survival-recipes-minecraft-1.21.11.png)

## Record, weave, and unlock

1. **Record.** Stand on a full block and right-click with an empty Route Spool. Walk 4–64 steps, then right-click again to save. Move one horizontal block at a time. A step can climb or drop one block. Sneak-right-click with the spool to clear its route.
2. **Weave.** Hold the recorded spool in your main hand and a plain banner in your offhand. Sneak-right-click a loom to weave your Route Banner.
3. **Mount.** Place a Route Lock. Sneak-right-click its top with the woven banner to mount it.
4. **Read.** Right-click the banner to open its map. Cyan marks the start, gold marks the finish, green marks a climb, and coral marks a drop. A mounted banner that fits its lock also shows a floor guide for five seconds from the moment you open the map.
5. **Unlock.** Stand on the square directly in front of the marked face, right-click the lock, and walk the route shown on the banner. A successful route sends a redstone pulse that gets longer with each recorded step.

## Locks and doors

- **Route Lock** accepts any mounted Route Banner. Walk that banner’s route to send a redstone pulse.
- **Bound Route Lock** remembers a reference pattern. Mount the reference banner and sneak-right-click the lock with an empty hand to pair it. A replacement banner must match at least **80%** of the reference. Once you mount an accepted banner, walk its recorded route.
- **Route Door** listens to one paired lock and ignores ordinary redstone. Holding a **Tension Lens**, sneak-right-click a lock, then sneak-right-click either half of the door. Keep both within 64 blocks in the same dimension. The door stays open for the duration of the route pulse.

Right-click a Bound Route Lock with the **Tension Lens** to see how closely its mounted banner matches the reference.

## Play The Last Shuttle

Explore Iona’s workshop in an eight-room Adventure campaign. Learn to weave and use banners, then repair routes, unfold bridges, reverse woven patterns, and pass a timed relay gate.

Open **Hints** in the Keeper’s Journal if you get stuck. Each room has three clues, from a nudge to a walkthrough. They unlock after 30, 75, and 150 seconds spent in that room. Your timer pauses when you leave and resumes when you return.

Room 1 starts with hands-on lessons. Read the six wall-mounted map guides as you weave a practice key, test a paired door, swap a banner with shears, and try the repair tools.

Right-click a **Brass Plaque** to read its inscription up close. The **Shuttle Loom** can weave route banners and apply regular banner patterns. Animated **Bobbin Lamps**, **Woven Panels**, **Yarn Racks**, **Route Start Tiles**, and **Cap Sockets** are available in the Creative inventory and the Survival recipe book.

Use the **Reverse Bobbin** on a placed Route Banner to read and walk its route from the other end. A **Loom Bridge** extends into a full walking surface when powered by redstone. Build your own mill with craftable woven panels, parquet, dyework tiles, brass trim, and linen, indigo, and madder plaster.

Install the mod from the same release as the map. Extract the world folder into your Fabric profile’s `saves` folder, then open it in **Singleplayer**. [Download The Last Shuttle](https://github.com/jade-loom/WalkingLoom/releases/download/v1.7.0/the-last-shuttle-1.7.0.zip)

Prefer to experiment in Creative? The lock gallery has both lock types, woven banners, and in-world guides. [Download the Creative lock gallery](https://github.com/jade-loom/WalkingLoom/releases/download/v1.2.0/walking-loom-creative-lock-gallery.zip)

[Changelog](CHANGELOG.md) · [Report an issue](https://github.com/jade-loom/WalkingLoom/issues)

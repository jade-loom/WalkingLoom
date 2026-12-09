# The Walking Loom

Record a walk, weave it into a banner, and use that banner as the key to a redstone lock. Your route can turn, climb, or drop, and the banner shows exactly where to walk.

**Minecraft Java Edition 1.21.11 · Fabric · Java 21**

[Download the mod v1.7.4](https://github.com/jade-loom/WalkingLoom/releases/download/v1.7.4/walkingloom-1.7.4.jar) · [Download The Last Shuttle](https://github.com/jade-loom/WalkingLoom/releases/download/v1.7.4/the-last-shuttle-1.7.4.zip) · [All releases](https://github.com/jade-loom/WalkingLoom/releases)

[How to weave](#record-weave-and-unlock) · [Survival recipes](#survival-recipes) · [Play the escape rooms](#play-the-last-shuttle)

![A route map, a woven banner, and the two locks illustrate recording a route, weaving a key, and opening a lock.](docs/images/walking-loom.png)

## Install

1. Set up a Minecraft **1.21.11** profile with **Fabric Loader 0.20.1 or later**. [Fabric installer](https://fabricmc.net/use/installer/)
2. Put the **Walking Loom** JAR and **Fabric API** in the profile’s `mods` folder. For multiplayer, install both on the server and each client. [Fabric API for 1.21.11](https://modrinth.com/mod/fabric-api/version/0.141.7%2B1.21.11)
3. Launch the Fabric profile with **Java 21**.

## Record, weave, and unlock

Hover over a Walking Loom item or block in your inventory to see what it does and how to use it.

1. **Record.** Stand on a full block and right-click with an empty Route Spool. Walk 4–64 steps, then right-click again to save. Move one horizontal block at a time. A step can climb or drop one block. Sneak-right-click with the spool to clear its route.
2. **Weave.** Hold the recorded spool in your main hand and a plain banner in your offhand. Sneak-right-click a vanilla loom or a **Shuttle Loom** to weave your Route Banner. Use the Shuttle Loom normally to add decorative banner patterns.
3. **Mount.** Place a Route Lock. Sneak-right-click its top with the woven banner to mount it.
4. **Read.** Right-click the banner to open its map. Cyan marks the start, gold marks the finish, green marks a climb, and coral marks a drop. All mounted banners show a floor guide for five seconds from the moment you open the map, including banners below a Bound Route Lock’s match threshold.
5. **Unlock.** Stand on the square directly in front of the marked face, right-click the lock, and walk the route shown on the banner. A successful route sends a redstone pulse for **10 ticks per recorded step**.

## Locks and doors

- **Route Lock** accepts any mounted Route Banner. Walk that banner’s route to send a redstone pulse.
- **Bound Route Lock** remembers a reference pattern. Mount the reference banner and sneak-right-click the lock with an empty hand to pair it. A replacement banner must match at least **80%** of the reference. Once you mount an accepted banner, walk its recorded route.
- **Route Door** listens to one paired lock and ignores ordinary redstone. Holding a **Tension Lens**, sneak-right-click a lock, then sneak-right-click either half of the door. Keep both within 64 blocks in the same dimension. The door stays open for the duration of the route pulse.

Right-click a Bound Route Lock with the **Tension Lens** to see how closely its mounted banner matches the reference.

Use a **Reverse Bobbin** on a placed Route Banner to flip the route end to end. Right-click the banner again to see the new path. A **Loom Bridge** extends into a full walking surface when powered by redstone and folds away when power stops.

## Play The Last Shuttle

Explore Iona’s workshop in an eight-room Adventure campaign. Learn to weave and use banners, then repair routes, unfold bridges, reverse woven patterns, and pass a timed relay gate.

Entering a different room or practice station clears your inventory and gives you that puzzle’s supplies. Your **Keeper’s Journal** stays with you.

The **Keeper’s Journal** opens to the room or practice station you’re in and gives you a short objective. Choose **Hints** for three clues, from a nudge to a walkthrough. They unlock after 30, 75, and 150 seconds spent in that area. Your timer pauses when you leave and resumes when you return.

Room 1 starts with hands-on lessons. Read the six wall-mounted map guides as you weave a practice key, test a paired door, swap a banner with shears, and try the repair tools.

The map supplies the **Keeper’s Journal**, **Iona’s Shuttle**, and **Selvedge Shears** as you play. Iona’s Shuttle records a walk like a Route Spool. Banners woven with it can be mounted on **Bound Route Locks** in Adventure Mode. The **Shuttle Seals** light up as you clear rooms.

Install the mod from the same release as the map. Extract the world folder into your Fabric profile’s `saves` folder, then open it in **Singleplayer**. [Download The Last Shuttle](https://github.com/jade-loom/WalkingLoom/releases/download/v1.7.4/the-last-shuttle-1.7.4.zip)

Prefer to experiment in Creative? The lock gallery has both lock types, woven banners, and in-world guides. [Download the Creative lock gallery](https://github.com/jade-loom/WalkingLoom/releases/download/v1.2.0/walking-loom-creative-lock-gallery.zip)

## Survival recipes

The Route Spool and Route Lock use the grid shown. Shapeless recipes accept ingredients in any slot. Click a chart to view it at full size.

### Route tools and redstone

[![Eight recipes. Route Spool takes a center stick with string on its four sides. Route Lock uses rows of iron–redstone–iron, redstone–cobblestone–redstone, and three iron ingots. Bound Route Lock uses a Route Lock and amethyst shard. Route Door uses an iron door, copper ingot, and redstone. Tension Lens uses a spyglass and copper ingot. Reverse Bobbin uses a Route Spool and amethyst shard. Loom Bridge uses spruce planks, copper ingot, and redstone. Shuttle Loom uses a loom, copper ingot, and cyan wool.](docs/images/crafting-route-tools.png)](docs/images/crafting-route-tools.png)

### Workshop blocks

Name a **Brass Plaque** at an anvil before placing it, then right-click to read it up close.

[![Six recipes. Brass Plaque uses a wooden sign and copper ingot. Bobbin Lamp uses a lantern, copper ingot, and string. Yarn Rack uses a stick, cyan wool, and orange wool. Route Start Tile uses copper ingot and cyan terracotta. Cap Socket uses copper and gold ingots. Woven Panel uses copper ingot and cyan wool and yields four.](docs/images/crafting-workshop.png)](docs/images/crafting-workshop.png)

### Mill walls, floors, and trim

**Woven Panel** and **Twill Wall** share the same ingredients and may compete for the same crafting result. Both are available in Creative.

[![Nine recipes, each yielding four blocks. Warp Board uses oak planks and string. Twill Wall uses cyan wool and copper ingot. Selvedge Wall uses purple wool and copper ingot. Shuttle Parquet uses spruce planks and orange dye. Dyework Tile uses terracotta and cyan dye. Loom Rib uses dark oak planks and copper ingot. Linen, Indigo, and Madder Plaster combine calcite with white, cyan, or pink dye respectively.](docs/images/crafting-mill-materials.png)](docs/images/crafting-mill-materials.png)

[Changelog](CHANGELOG.md) · [Report an issue](https://github.com/jade-loom/WalkingLoom/issues)

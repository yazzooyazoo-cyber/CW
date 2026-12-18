# CWFlash

An unofficial fan-made Minecraft mod inspired by The Flash. Minecraft 1.20.1, Forge 47.4.0, Java 17.

## Run it

1. Install [Java 17 (Temurin)](https://adoptium.net/temurin/releases/?version=17) and [IntelliJ IDEA](https://www.jetbrains.com/idea/download/).
2. Open this folder in IntelliJ and let Gradle finish. The first time downloads Minecraft and can take a while.
3. In the Gradle panel, run `Tasks > forgegradle runs > runClient`, or type `gradlew runClient` in the terminal.

`gradlew build` makes the mod file in `build/libs`. GitHub also builds it on every push, under the Actions tab.

## Try it in game

Make a world with cheats on, then:

| Do this | What happens |
| --- | --- |
| `/cwflash power give @s cwflash:speedster` | You become a speedster |
| Press `V` | Speed on or off |
| Press `G` / `B` | Gear up / down |
| Press `R` | Phase (level 3) |
| Press `H` | Blur (level 2) |
| Press `N` | Throw lightning (level 5) |
| Press `K` | Customise your lightning and phasing |
| Press `J` | Suit up from a ring, or shrink your suit into one |
| Press `U` | Hood up or down |
| `/cwflash speedster level @s 20` | Unlocks everything |
| `/cwflash speedster refill @s` | Refills energy |
| `/cwflash power info @s` | Shows your power |
| `/cwflash power remove @s` | Removes your power |

Running with speed on uses energy and earns XP. Balance settings are in the world's `serverconfig/cwflash-server.toml`.

## Speedster abilities

| Ability | Level | How it works |
| --- | --- | --- |
| Lightning trail | 1 | Appears while you run with speed on. Press `K` to change it |
| Blur | 2 | Vibrate so your name tag is hidden |
| Phasing | 3 | Go through walls. Projectiles and hits pass through you, at an energy cost |
| Shake off | 3 | Starting to phase removes fire, freezing and stuck arrows |
| Reach through | 3 | While phasing, right click a wall with an empty hand to use the chest, door or lever behind it |
| Lightning throw | 5 | Run 60 blocks to charge it. It hurts and slows, and turns sand into glass |
| Phase a train | 8 | Phase while in a minecart and every linked cart (up to 16) goes through obstacles too |
| Phase strike | 10 | While phasing, punch with an empty hand. Ignores armour |

If you run out of energy inside a wall you are thrown back out and hurt. You cannot phase through blocks in
`data/cwflash/tags/blocks/phase_proof.json` (bedrock, barriers, reinforced deepslate and end portal frames).

## Suits, rings and stands

There are three original suits: Slipstream, Cinderline and Nightglass. They are in the CWFlash creative tab, can be
crafted, and protect like iron armour. Anyone can wear them, not just speedsters.

- **Suit ring:** put on a suit and press `J` with an empty ring anywhere in your inventory. Press `J` again to suit up.
  The gem shows which suit is inside. Other armour you were wearing is kept in the ring and put back on afterwards.
- **Suit stands:** the Lab Suit Stand is bright, and the Hidden Vault Suit Stand is dark. Right click to swap suits with one,
  or right click holding a ring to move a suit between the ring and the stand.

To use your own artwork, replace the pictures in `assets/cwflash/textures/models/suit`. They use the player skin layout,
at any size that is a multiple of 64x64. `SuitModel` shows where the belt, emblem, cuffs and lowered hood go.

## Where things are

| Folder | What it does |
| --- | --- |
| `power` | The power system every metahuman plugs into, and the list of powers (`ModPowers`) |
| `power/speedster` | Super speed. `SpeedsterStats` has the numbers and unlock levels, `SpeedsterStyle` the look, `Phasing` and `LightningThrow` the abilities |
| `event` | Attaches, runs and syncs powers, and changes game rules for phasing |
| `network` | Messages between server and client |
| `client` | Keys, HUD, lightning drawing and the customise screen |
| `suit` | Suits, suit rings and suit stands |
| `command` | The `/cwflash` commands |

## Add a new power

Each player has one power at a time. Giving them another replaces it.

1. Make a class that extends `Power`. Put its saved data in `save` and `load`, and what it does in `serverTick` and `onInput`.
2. Add a line to `ModPowers`:
   ```java
   public static final RegistryObject<PowerType> FROST =
           POWERS.register("frost", () -> new PowerType(FrostPower::new));
   ```
3. Add its name to `en_us.json`: `"power.cwflash.frost": "Frost"`.

Saving, syncing, keys and the give command then work without extra code. Call `markDirty()` whenever saved data changes.

## Roadmap

- [x] Player power data: saved, synced, kept after death
- [x] Speedster basics: speed, gears, energy, XP, levels
- [x] Lightning trail, phasing, blur and lightning throw, with a customise screen
- [ ] More speedster abilities: wall and water running, time travel
- [x] Suits, suit rings and suit stands
- [ ] Metahuman powers, each with its own controls and effects
- [ ] How players get powers, such as a particle accelerator
- [ ] Tech: workbench, gadgets and weapons in the style of Cisco and Harry
- [ ] Central City map

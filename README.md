# CWFlash

An unofficial addon for **[SpeedsterHeroes](https://www.curseforge.com/minecraft/mc-mods/speedster-heroes)** by Lucraft,
for Minecraft 1.12.2.

The suits, suit rings and speedster powers come from SpeedsterHeroes, which has to be installed. Nothing from it is
included here. SpeedsterHeroes and Lucraft: Core are made by Lucraft, who is not involved in this addon.

The old standalone mod for Minecraft 1.20.1 is on the `cwflash-1.20.1` branch.

## Play it

Install Forge 1.12.2 and put these in your `mods` folder:

1. [Lucraft: Core](https://www.curseforge.com/minecraft/mc-mods/lucraft-core/files/3775980) 1.12.2-2.4.17
2. [SpeedsterHeroes](https://www.curseforge.com/minecraft/mc-mods/speedster-heroes/files/2996769) 1.12.2-2.2.1
3. CWFlash, from the newest run on this repo's Actions page

## What it adds

| Feature | How it works |
| --- | --- |
| Suit stands | Lab Suit Stand and Hidden Vault Suit Stand. Right click to swap suits, or use a suit ring on one to move a suit between them |
| Hood key (`U`) | Takes your mask off and tucks it into the chestplate, or puts it back on |
| Blur (`H`) | Speedsters shake and their name tag is hidden |
| Phase strike | While phasing, punch with an empty hand. Ignores armour |
| Reach through | While phasing, right click a wall with an empty hand to use the chest, door or lever behind it |
| Shake off | Starting to phase removes fire and stuck arrows |
| Phase a train | Phase while in a minecart and every linked cart goes through obstacles too |
| Lightning glass | Thrown lightning turns sand into glass |

In SpeedsterHeroes, phasing unlocks at level 18 and the lightning throw at level 21.

Settings are in `config/cwflash.cfg`. Keys can be changed in Options, Controls.

## Work on it

Open the folder in IntelliJ, set the Gradle JVM to Java 25 in Settings > Build Tools > Gradle, and run the Gradle task
`runClient`. It downloads Minecraft, Java 8 and both of Lucraft's mods by itself, so the first time takes a while. `gradlew build` makes the mod file in `build/libs`.

| Folder | What it does |
| --- | --- |
| `Speedsters` | Every question the addon asks Lucraft's mods, such as "is this player phasing?" |
| `stand` | The suit stands |
| `phasing` | Phase strike, reach through, shake off and trains |
| `hood`, `blur` | What those keys do |
| `network` | Messages between server and client |
| `client` | Keys and drawing |

## Roadmap

- [x] Suit stands, hood, blur and phasing tricks
- [ ] Metahuman powers for non-speedsters
- [ ] Tech and weapons in the style of Cisco and Harry
- [ ] Central City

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

### Resonance, a metahuman power

A vibration power inspired by what Cisco can do in the show, with its own name and look. You can only have one power,
so a speedster can't have it too. Craft a Tuning Crystal (an eye of ender, 4 quartz and 4 glowstone dust) and right
click it. Using the abilities earns the XP that unlocks the rest. They use Lucraft: Core's ability bar and keys.

| Ability | Level | How it works |
| --- | --- | --- |
| Echo Sight | 1 | Hold something another player or a mob dropped, and a small model of where they are now appears in front of you. A bed shows your home. Touch a block with an empty hand to see what was broken, placed, blown up or killed there since the server started. Blurring or phasing speedsters can't be seen |
| Shockwave | 1 | Throws back whatever is in front of you, turns arrows around and shatters glass. Aim at the ground to launch yourself or break a fall |
| Pulse | 3 | Outlines everything alive nearby through walls. Anyone with a power is violet and named, and breaches show too |
| Breach | 5 | Open two and they lead to each other, even between dimensions. Players, mobs, items and arrows keep their speed. Sneak to open one flat on the ground, or under whoever you look at. Look at your own to close both |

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
| `resonance` | The Resonance power, and `resonance/breach` for breaches |
| `network` | Messages between server and client |
| `client` | Keys and drawing |

## Roadmap

- [x] Suit stands, hood, blur and phasing tricks
- [x] First metahuman power: Resonance
- [ ] More metahuman powers
- [ ] Tech and weapons in the style of Cisco and Harry
- [ ] Central City

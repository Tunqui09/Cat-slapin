# Cat Slapping (Forge 1.8.9)

Punch, mine or fight and turn into a slapping animal (with music!).

Port of the Fabric / Forge 1.20.1 version to **Forge 1.8.9** (11.15.1.2318).

## Playing

Hit a tree with your bare hand and you turn into a cat. Press **Esc** and use the
**Cat Slapping Options** button (bottom-left corner) to pick the animal, choose what triggers it
(trees, any block, mobs, any click...) and set the music on/off and its volume.
Settings are saved in `config/catslapping.properties`.

Install the mod on the **server and on the clients**. Every player sees the animal the others picked.
The mod is optional on either side: without it on the server you still see your own animal, and
players without it just look normal.
(The 1.8.9 version only talks to other 1.8.9 Forge installs of the mod.)

## Building

1.8.9 modding needs the old toolchain: **JDK 8** and **Gradle 2.14.1** (ForgeGradle 2.1).
Newer JDKs (9+) cannot run this Gradle version.

    gradle setupDecompWorkspace
    gradle build

The jar is `build/libs/catslapping-1.8.9-1.2-forge.jar`. Put it in `mods/` (Forge 1.8.9).
For IntelliJ / Eclipse run `gradle idea` / `gradle eclipse`, then `gradle runClient` to test.

## Adding a cat

Drop two sprite sheets in `assets/catslapping/textures/entity/` and add a line to
`assets/catslapping/cats.json` (and optionally a name in the `.lang` files).

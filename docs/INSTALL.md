[← Project Gambling](../README.md) · [Русский](INSTALL.ru.md)

# Installation

## Downloads and requirements

| Component | Version |
| --- | --- |
| Minecraft | 1.20.1 |
| Java | 17 |
| Loader | [Forge 47.4.0 or later in 47.x][forge] |
| ProjectE | [PE1.0.1][projecte] |
| Project Gambling | `ProjectGambling-1.0.5-1.20.1.jar` |

Download ProjectE and [Project Gambling][curseforge] separately for Minecraft 1.20.1.

## Singleplayer

1. Open or create a **Minecraft 1.20.1 Forge** profile in your launcher.
2. Open that profile's game folder and place both JARs in `mods/`.
3. Start the profile and load a world.
4. Open a **Transmutation Table** or **Transmutation Tablet**. Select **Gambling** in the transmutation window. The button follows your Minecraft language.

## Dedicated server

1. Stop the server and match its Minecraft version, loader, and Java version to the table above.
2. Put both JARs in the server's `mods/` folder. Each player needs the same mod versions in their own profile's `mods/` folder.
3. Start the server and join. Open the Transmutation Table or Tablet, then select **Gambling**.

The loader creates the world configuration at `<world>/serverconfig/projecte_gambling-server.toml`. See the [game guide](../GUIDE.md#configuration) for settings and administrator commands.

## Upgrade from an older build

1. Stop Minecraft or the server and back up the world folder.
2. Move the older Gambling JAR out of `mods/`, then place the new JAR there. Update both sides in multiplayer.
3. Load the world. The mod migrates supported legacy settings, player history, and statistics. Keep the existing client and world configs. Version 1.0.5 retains stored history, statistics, active Slots rounds and Lottery tickets. Prepaid Plinko drops settle from saved player data. Crash and Mines use their existing restart rules.

To roll back, restore the world backup made before the upgrade.

## If the button is missing

- Check **Mods** in the Minecraft main menu. Both **ProjectE** and **Project Gambling** should be listed.
- Check that both JARs are in the active profile's `mods/` folder and match its Minecraft version and loader.

[forge]: https://files.minecraftforge.net/net/minecraftforge/forge/index_1.20.1.html
[projecte]: https://www.curseforge.com/minecraft/mc-mods/projecte/files/4901949
[curseforge]: https://www.curseforge.com/minecraft/mc-mods/projecte-gambling

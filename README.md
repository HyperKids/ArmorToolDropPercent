# ArmorToolDropPercent

A Minecraft (Paper) plugin that protects a configurable percentage of a player's equipped armor and best tools on death.

## Features
- **Armor Protection:** On death, 75% (configurable) of your equipped armor pieces (helmet, chestplate, leggings, boots) are randomly selected to be kept. The rest drop as normal.
- **Tool Protection:** The plugin identifies your single best tool of each type (sword, axe, pickaxe, shovel) from your inventory. 75% (configurable) of these unique tools are kept, the rest drop as normal.
- **Everything Else:** All other items, including duplicate or lower-tier tools and all non-armor, non-tool items, drop as normal.
- **Configurable:** You can set the percentage of gear to protect and whether to round up or down in the config.
- **MiniMessage Support:** All messages use MiniMessage formatting for modern, styled chat output.
- **Simple Messaging:** Players are told exactly what gear was protected after dying, or if no gear was protected.

## Usage
- On death, protected gear is removed from the drops and returned to the player after they respawn.
- Use `/armordrop reload` to reload the configuration.
- Permissions:
  - `armordrop.admin` — Allows use of admin commands.
  - `armordrop.bypass` — Bypasses gear protection (all items drop).

## Configuration
- `protection.percent`: Percentage of gear to protect (default: 75)
- `protection.round-up`: Whether to round up (true) or down (false) when calculating how many items to keep
- `messages.enabled`: Whether to send chat messages when gear is protected

## Known Bug
If a player dies, and then the server restarts **before** they respawn, the items that should have been kept in their inventory will actually drop on the ground after they respawn. This is because the plugin stores protected items in memory only, and does not persist them across server restarts.

## Requirements
- PaperMC 1.20+ (should work on any modern Paper version)
- Java 17+

## License
MIT


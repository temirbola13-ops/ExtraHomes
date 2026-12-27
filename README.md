# ExtraHomes

Client-side Fabric mod for Minecraft 1.21.11.

## Commands
- `/ssethome <name>` — save current position.
- `/shome [name]` — list saved homes or request teleport through the server command `/tp2p X Y Z`.
- `/sdelhome <name>` — delete a saved home.

Home names are limited to English letters, digits and underscores. Data is stored in `.minecraft/config/ExtraHomes/homes.json`, grouped by server so the same file can be copied to another PC.

## Build
Use Java 21 and Gradle: `gradle build`. The remapped mod JAR is created in `build/libs/`.

# Weather Flux EAS Improvements

A Minecraft mod adding improvements to Weather Flux's EAS System.

### THIS MOD REQUIRES WEATHER FLUX

![WarnGen Image](https://cdn.modrinth.com/data/cached_images/e9c5a704912a47cf2eac49f46b7f78d308122800.png)

## Features

- Interactive WarnGen and WatchGen
- Town and county system

---

## Commands
`/eas-improvements worldcanvas` - Manually draw towns and counties

`/eas-improvements town create <name> <color> <size> <coordinates>` - Create a town

`/eas-improvements town edit <name> color <color>` - Edit the color of a town\
`/eas-improvements town edit <name> coordinates <size> <coordinates>` - Edit the center and size of a town\
`/eas-improvements town edit <name> name <newName>` - Change the name of a town

`/eas-improvements town remove <name>` - Remove a town

`/eas-improvements county create <name> <color> <coordinates>` - Create a county

`/eas-improvements county edit <name> color <color>` - Edit the color of a county\
`/eas-improvements county edit <name> coordinates <coordinates>` - Edit the vertices of a county\
`/eas-improvements county edit <name> name <newName>` - Change the name of a county

`/eas-improvements spc <player>` - Assign SPC permission to a player\
`/eas-improvements spc <player> revoke` - Revoke SPC permission from a player

`/eas-improvements wfo <player> <level>` - edits WFO perms depending on the level\
Level 0 (Revoke): No WFO permissions."\
Level 1: Permission to issue standard warnings."\
Level 2: Everything in Level 1 + permission to issue custom SPS text warnings."\
Level 3: Everything in Level 2 + permission to place, edit, and manage a WFO broadcaster, and assign other players Level 1 WFO permissions.

`/eas-improvements config` - Opens config

`/town create <name> <color>` - Survival friendly command that makes a town\
`/town remove` - Survival friendly command that removes the player executing the command's town

---

## Config
`townSize` - Default: 128. Modify the survival town size\
`toggleSurvivalTownCreation` - Default: 1. 0 is no survival town creation allowed, 1 is survival town creation allowed

---

### [Join the discord!](https://discord.gg/72aZNtAdE3)
Join the discord to report issues, make suggestions, and get development updates.

### [CurseForge](https://www.curseforge.com/minecraft/mc-mods/weather-flux-eas-improvements)

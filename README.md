# FarmHand (Fabric, Minecraft 26.1.2)

A client-side bot that takes over your player to mine an area or farm crops.

## Build on GitHub
1. Create a repository and upload **everything** in this folder, including the hidden `.github` folder.
2. Open the **Actions** tab and wait for `build`.
3. Download the `farmhand-jar` artifact and unzip it.

## Install
Install Fabric Loader for 26.1.2, then put Fabric API and `farmhand-1.0.0.jar` in your `mods` folder.

## Use
| Key | Action |
|---|---|
| K | Menu |
| J | Start / stop |
| [ and ] | Set corners on the block you look at |
| \ | Set the drop-off chest |

Mining: pick two opposite corners (height counts), set a chest, carry pickaxes, shovels and food, press J.
Carry cobblestone or dirt so it can pillar up.

Farming: set corners on the farmland. It harvests ripe crops and replants them.

Tip: press F3 + P so the game does not pause when you switch windows.

## Limits
- It does not swim, open doors, use ladders or fight mobs.
- Pathfinding is for short distances, so keep the chest near the area.
- Falling gravel, sand and water pockets can still cause trouble. Test in a creative copy of your world first.
- Many servers ban bots. Use it in single player or where it is allowed.

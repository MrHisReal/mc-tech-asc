# Computer upload playtest

## Resume a saved visit

[Issue #18](https://github.com/MrHisReal/mc-tech-asc/issues/18) passed in a fresh single-player world in Prism Launcher with Minecraft 1.21.1 and NeoForge 21.1.217.

| Checkpoint | Observation |
| --- | --- |
| Before upload | The redstone lamp at `(1, 100, 0)` was dark. Hotbar slot 1 held an iron pickaxe with 37 durability used. Slot 2 held seven redstone dust. |
| Save and Quit | The player turned on the **Base lamp** lever, stood directly beneath its sign and chose **Save and Quit to Title**. The last interior position was `(8.58042734922981, 64.0, 6.501076010777255)`. |
| Reopen after restarting the client | The player loaded the same world at exactly the saved position. The wall lever at `(8, 65, 6)` was still on. Both hotbar slots were empty. [View on reopening](playtest/save-reopened.png) |
| First movement | Walking west moved the player to `(7.54, 64, 6.50)` beneath the same wall, with both slots still empty. The player retraced the floor strip and pressed **Log out**. |
| Back at the controls | The player faced the computer at the original position, `(0.5, 100, 2.65)`, with 20 health. The same adjacent lamp was lit. Before any tool use, slot 1 again held the iron pickaxe with 37 durability used, and slot 2 held all seven redstone dust. [View on return](playtest/save-return.png) |

# Computer upload playtest

## First cable connection

In a fresh Creative world on Minecraft 1.21.1 with NeoForge 21.1.217, the player placed a computer facing west, a lamp directly north, and a second lamp four blocks east. Three cable blocks connected the back of the computer to the eastern lamp.

| Player action | Observed in the client |
| --- | --- |
| Enter through the screen with both lamps dark. | The sign read **Base lamp** and **Lamp 4 blocks east**. The lever was off. [Connected sign](playtest/cable-connected.png) |
| Flip the lever on and log out. | Both lamps lit. [Powered lamps at the base](playtest/cable-powered.png) |
| Break the middle segment and re-enter. | The eastern lamp went dark and the northern lamp stayed lit. The lever remained on and the sign read **No cabled lamp**. [Sign after the cut](playtest/cable-cut.png) |
| Log out, replace the segment, and enter again. | The eastern lamp relit before the player entered. The same room again showed **Lamp 4 blocks east**. |
| Switch the lever off and log out. | Both lamps went dark. |

## First visit and interruptions

The runs used Minecraft 1.21.1, NeoForge 21.1.217, and Java 21 in dedicated Prism Launcher instances. A temporary driver operated the clients' normal movement, Use, and mining controls. The observer joined the host's world over loopback. Each interruption run started with 20 health, an iron pickaxe with 37 durability used in slot 1, and seven redstone dust in slot 2.

| Run | What the players observed |
| --- | --- |
| Computer alone | Two uploads through the front screen arrived beside **Log out** at the same position. The button returned the player to the original position and facing. |
| Ordinary visit | The player arrived empty-handed and the client played the fan sound. The quartz strip led six blocks to the glowing bend, then four blocks right to **Base lamp**. Using the lever played its click and left its handle on. On return, the original lamp was lit and the two stacks were restored. [View from the entry](playtest/ordinary-entry.png) |
| Muted visit | With sound off, the player followed the visible bend to the labeled lever and retraced the strip to **Log out**. |
| Observer wake | The observer saw the body stay at the controls holding the pickaxe while the occupant walked inside. Using the body returned the occupant with 20 health and both stacks intact. |
| Zombie wake | A zombie attacked the body. The occupant returned to the controls with 17 health and both stacks intact. |
| Break before and after the flip | In two fresh runs, the observer broke the occupied computer. Both times the player faced its former position with 20 health, the original pickaxe damage, and seven dust. They walked and placed one dust immediately. The lamp stayed dark in the first run and lit in the second. [View after the lit break](playtest/break-on-return.png) |
| Mining the exit | A survival player tried to mine the logout button and its backing. Both stayed in place, and the button still returned the player to the base. |
| Two computers sharing a lamp | The shared lamp stayed lit when the powered computer broke. Switching the second computer's lever on and then off turned the same lamp dark. |

## Resume a saved visit

[Issue #18](https://github.com/MrHisReal/mc-tech-asc/issues/18) passed in a fresh single-player world in Prism Launcher with Minecraft 1.21.1 and NeoForge 21.1.217.

| Checkpoint | Observation |
| --- | --- |
| Before upload | The redstone lamp at `(1, 100, 0)` was dark. Hotbar slot 1 held an iron pickaxe with 37 durability used. Slot 2 held seven redstone dust. |
| Save and Quit | The player turned on the **Base lamp** lever, stood directly beneath its sign and chose **Save and Quit to Title**. The last interior position was `(8.58042734922981, 64.0, 6.501076010777255)`. |
| Reopen after restarting the client | The player loaded the same world at exactly the saved position. The wall lever at `(8, 65, 6)` was still on. Both hotbar slots were empty. [View on reopening](playtest/save-reopened.png) |
| First movement | Walking west moved the player to `(7.54, 64, 6.50)` beneath the same wall, with both slots still empty. The player retraced the floor strip and pressed **Log out**. |
| Back at the controls | The player faced the computer at the original position, `(0.5, 100, 2.65)`, with 20 health. The same adjacent lamp was lit. Before any tool use, slot 1 again held the iron pickaxe with 37 durability used, and slot 2 held all seven redstone dust. [View on return](playtest/save-return.png) |

# Computer upload playtest

## Aether Core absorption

In a fresh Survival world on Minecraft 1.21.1 and NeoForge 21.1.217, the player placed an Aether Core with ordinary stone on its east face. The client held the same standing-height camera at a 70° field of view for the first conversion. The screenshots show the final run on `f6923fb`.

| Player action | Observed in the client |
| --- | --- |
| Face the Core and use one unit from a stack of four Matter. | The single mint square became a lit rail. A stepped seam crossed the east stone while it was still intact. Three Matter remained in hand. [Waiting](playtest/aether-core/waiting.png) · [Marked stone](playtest/aether-core/active-seam.png) |
| Watch the target, then place another stone west of the Core. | The east stone folded in place and left one Matter and one Liquid. Both stayed in the cleared footprint. The west stone stayed intact for nine seconds with the stack still in hand. [Fold](playtest/aether-core/fold.png) · [Drops](playtest/aether-core/drops.png) |
| Walk into the east footprint, return to the Core, and use one more Matter. | The player collected both drops, bringing the inventory to four Matter and one Liquid. The second deposit converted the west stone. |

In a second run, the player left the east-side drops on the ground and marked the west stone three times, paying with Matter, Liquid, then Gas. Each empty-hand tap returned one unit of the same form. From the fixed camera, the seam disappeared, the rail returned to one square, and the west stone stayed intact. The player could still walk east to collect the first yield. [Gas deposit](playtest/aether-core/marked-gas.png) · [After cancellation](playtest/aether-core/cancelled-gas.png)

In a follow-up Survival run, the player aimed at the Core with four Matter and held Use for 7.5 seconds. Only the east stone folded. The west stone stayed intact, the rail returned to waiting, and three Matter remained in the stack. A fresh press with a single Matter then marked a stone at the end of an enclosed passage. Holding Use with the now-empty hand kept the mark active. The stepped seam appeared on the only exposed face before the stone folded. [Tunnel before deposit](playtest/aether-core/tunnel-waiting.png) · [Marked tunnel face](playtest/aether-core/tunnel-marked.png)

## Field-service terminal visit

Two Minecraft Java 1.21.1 clients running NeoForge 21.1.217 shared a fresh Creative world over loopback. The west-facing computer stood at `(0, 100, 0)`. A lamp touched its north face, and three straight cables joined its rear socket to a lamp at `(4, 100, 0)`. The physical lever was the only power source.

The visiting client used its usual GUI scale of **2** at **854 × 480**, giving a **427 × 240** logical screen, with a 70° field of view and master volume at zero. A temporary driver supplied movement, block placement, mining, Use and panel inputs to the two game clients.

| Player action | Observed in the game |
| --- | --- |
| Inspect the rear connection, approach from four blocks west, then open the inventory. | Both lamps started dark. The pale bezel outlined the dark screen at standing eye height. The same outline was visible in hotbar slot three of the Creative inventory. At the rear, the striped jacket met a raised collar inside the square socket. [Four-block view](playtest/field-terminal/approach.png) · [Inventory](playtest/field-terminal/inventory.png) · [Rear connection](playtest/field-terminal/rear.png) |
| Use the front screen, follow the floor, then use the display above the lever. | The two pale tracks kept a dark gap between them along the six-block approach, around the lit right turn and along the four-block arm to the station. Both the wall and the panel read **Lever OFF** and **Cable Lamp 4 blocks east**. [Lit bend](playtest/field-terminal/bend.png) · [Wall above the lever](playtest/field-terminal/wall-off.png) |
| Click **Done**, use the lever once, reopen the panel, then press **Esc** and use **Log out**. | The command changed to **ON**, and the cable row still showed **Lamp 4 blocks east**. Both lamps were lit back at the base. [Connected panel](playtest/field-terminal/panel-connected.png) |
| Break the middle cable and allow the east lamp to settle. Re-enter through the same front screen. | The east lamp went dark and the north lamp stayed lit. The visitor returned to the same room entrance at `(4.5, 64, 12.5)`. Both surfaces read **ON** and **No cabled lamp**. Esc returned the visitor to the raised lever. Opening the panel again gave the same reading. [Cut at the base](playtest/field-terminal/cut-base.png) · [Panel after the cut](playtest/field-terminal/panel-cut.png) |
| Leave the panel open while the second player replaces the middle segment. | The destination changed in place to **Lamp 4 blocks east**. The command stayed **ON**, and the observer at the base saw the east lamp relight. |
| Keep that panel open while the second player enters and operates the lever. | The visiting player saw the command change to **OFF** and back to **ON** as the second player flipped it twice. The destination stayed **Lamp 4 blocks east** throughout. |
| Close the panel, flip the lever OFF, check the display, then retrace the tracks to **Log out**. | The panel showed **OFF** with **Lamp 4 blocks east**. Both lamps went dark. The exit restored the exact pre-upload position and facing, rounded here to `(-1.624, 100, 0.513)`, yaw −90.452°, pitch 33.117°. |

The grayscale crops below show the wall and panel with the cable connected (top) and cut (bottom). The raised handle and **ON** persist in all four views. The continuous cable line in the top pair becomes two ends with a visible gap in the bottom pair, where **No cabled lamp** remains legible.

![Four grayscale crops showing both surfaces before and after the cable cut](playtest/field-terminal/grayscale.png)

### Saved room, interruption and accessibility

| Check | Observation |
| --- | --- |
| Load a copy of a visit saved at the old sign station. | The player resumed at `(7.290, 64, 6.505)` with the display in the former sign position, immediately above the powered lever at `(8, 65, 6)`. The west-wall exit button still returned the player to the base. |
| Inspect in the saved room with system narration enabled. | The client supplied the narration text “Base lamp. Lever: ON. Cable: Lamp 4 blocks east.” **Done** had keyboard focus and was the only button. Enter, Esc and clicking **Done** each returned the visitor to the same view of the wall. |
| Cut the cable with the lever OFF. Then break the occupied computer. | The open panel showed **OFF** and **No cabled lamp**. Breaking the computer during inspection closed the panel and returned the visitor to the base with the original pickaxe and seven redstone dust. |
| Connect a lamp on three axes while inspecting an upgraded room. | A test fixture placed a bent run ending 18 blocks east, 15 south and 13 up. Both surfaces wrapped the full offset onto two lines. At scale 2 the panel grew from 176 × 112 to 176 × 121 logical pixels, with **Done** still visible below both rows. The narration text included all three directions. [Wrapped wall](playtest/field-terminal/wrapped-wall.png) · [Wrapped panel](playtest/field-terminal/wrapped-panel.png) |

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

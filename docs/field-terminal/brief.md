# Computer Upload · Field-service terminal

**Implementation brief for Minecraft Java 1.21.1 and NeoForge 21.1.217.** The computer is a graphite field-service terminal. Its broad ceramic bezel marks the entrance. Once inside, that bezel becomes two pale conductors underfoot. They turn toward a wall station where the player can read the circuit and put a hand on its lever.

![Front and rear at standing eye height, connected and disconnected diagnostic panels, approach, inventory and room plan](review.png)

## One visit

| Player moment | What the player sees and does |
| --- | --- |
| Approach | From four blocks away, look for the wide pale frame around dark glass. The mint prompt becomes visible up close. Use the front face to enter. A square socket and narrow collared cable identify the opposite face. |
| Cross the threshold | Arrive facing down the existing corridor. The pale frame opens into two straight ceramic strips in a graphite floor. Keep the darker circuit band at hand height on the walls. The floor should carry the eye farther than the wall pattern does. |
| Make the turn | Follow the strips six blocks north to the lit elbow, then four blocks east. Both traces turn ninety degrees without crossing. Preserve the pool of light at the bend and the task light above the lever. |
| Read Base lamp | A recessed display occupies the sign position immediately above the lever. Keep **Base lamp** readable head-on. On approach, show the lever glyph and command, then the cable glyph and destination. Allow wrapping across the face. The physical lever remains visible immediately below. |
| Inspect or operate | Use the display for a larger readout. **Done** or **Esc** closes it and restores the same view of the wall. Use the vanilla lever directly to change the command. A player who already knows the station can flip it in one action. |
| Return | Retrace the paired strips to the entry. Keep **Log out** above its existing button on the west wall. Use a small ceramic mounting plate so the button is visible from the return path. Press it to return to the original position and facing at the base. |

The current screenshots show a glowing sign over the lever and a single pale floor strip. The exterior already has a mint prompt, and its side vents also appear on the rear. The proposed display addresses the point where the player knows the desired command but cannot see the distant lamp. [First visit](../../README.md) · [Cable behavior](../first-cable.md) · [Observed visit and screenshots](../playtest.md) · [Room geometry](../../src/main/java/dev/mctechasc/Interior.java)

## The display above the lever

Keep two persistent rows in the same order on the wall and in the GUI. The first describes the command at the computer. The second identifies the distant lamp that can receive it. A lamp touching the computer can remain lit after a cable cut. Another redstone source can also light a disconnected lamp, so the GUI makes no claim about its brightness.

| Lever row | Cable row | Read it as |
| --- | --- | --- |
| Raised handle · **ON** | Continuous line between two terminals · **Lamp 4 blocks east** | The computer commands ON and a route reaches this lamp. |
| Raised handle · **ON** | Two visibly separated ends · **No cabled lamp** | The command persists. There is currently no valid route to a distant lamp. |
| Lowered handle · **OFF** | Continuous line · **Lamp 4 blocks east** | The lamp is still connected. The computer has withdrawn its command. |
| Lowered handle · **OFF** | Separated ends · **No cabled lamp** | The lever is off and the cable has no target. |

Use mint for a complete link and amber for an open link. Leave a visible gap between the open ends in monochrome. **No cabled lamp** also covers a computer with no cable installed. Only the world scene establishes that a particular segment was cut.

The mockups use **176 × 112 logical GUI pixels**, Minecraft’s bitmap lettering and integer coordinates. Center the panel in scaled screen coordinates. The upper row and lower row are readouts. Put paired ceramic brackets on **Done**, the only focusable control. Mouse, keyboard and narration should identify the same control. Read the title and both labeled values on open. Allow the cable row and panel to grow for wrapped text, multi-axis offsets and localized labels. [Connected mockup](gui-connected.png) · [Cut mockup](gui-cut.png)

Use the originating computer’s powered state and the existing cable endpoint lookup for both readouts. Derive direction and distance from the endpoint offset in world coordinates. Refresh while the GUI is open, on re-entry and when another player changes the route or lever. Closing the panel sends no command. Close it if the visit ends. For saved rooms, update the existing station at its known coordinates when the room is reused. Preserve the lever position, its support, the exit and the player’s saved return location. [Control state and offset formatting](../../src/main/java/dev/mctechasc/BaseLamp.java) · [Route lookup](../../src/main/java/dev/mctechasc/CableBlock.java) · [Visit lifecycle](../../src/main/java/dev/mctechasc/Visits.java)

## Model and texture handoff

| Part | Geometry, material and pixel rules |
| --- | --- |
| Computer | One block occupies 16 × 16 × 16 model units. Build the bezel and rear plate with integer cuboids. Recess the 12 × 6 screen window one unit. Use the broad ceramic frame for distance and the separated secondary rail and cursor for close inspection. Keep the chassis vents quiet. |
| Rear and cable | Center a 10 × 10 socket opening on the rear. Seat a 6 × 6 jacket against the contact, with an 8 × 8 collar near the joint. Two parallel marks follow the cable length. They describe the jacket at every power state. |
| Floor and walls | The straight floor tile has two 2-pixel ceramic tracks at columns 4–5 and 10–11. Their edge positions match the elbow and its rotated straight. Preserve the corner block’s light emission. Use restrained, repeating mint traces on the wall band. |
| Surface palette | Graphite `#373F42`, dark edge `#1D2629`, ceramic `#DFDFCA`, ceramic shadow `#A5AF9F`, recessed glass `#102B2A`, mint `#98E7C5`, amber `#FFC17D`. Build highlights and seams with flat texels. |

The existing computer faces and cable are 16 × 16 PNGs. The existing circuit panel is 32 × 32. The prototype uses opaque 16 × 16 PNGs for all block surfaces. If retaining the 32 × 32 wall atlas density, upscale the wall sample 2× with nearest-neighbor sampling. Projecting the three principal faces onto a 16-pixel inventory icon showed that the glass opening and bezel survive reduction. Treat the cursor and vent slats as close-range details. The inventory study is a pixel projection, and the actual item uses the block model. [Texture studies](prototype/textures) · [Native-size inventory study](inventory.png)

The Blender blockout was built from the prototype JSON elements with nearest-neighbor texture sampling. One Blender unit equals one block. Open the **Computer Upload | One-block terminal** collection. The **Entrance** and **Rear socket** cameras both stand 1.62 units above the floor. The review sheet shows their renders and a separate four-block approach. [Blender scene](terminal.blend) · [Computer model study](prototype/computer.json) · [Straight cable study](prototype/cable-straight.json)

For implementation, map each sample PNG to the resource name in its JSON, for example `front.png` to `textures/block/terminal_front.png`. Author the screen on local north and the socket on local south. Reuse the existing facing rotations and the computer item's block-model parent. The current cable uses one full-cube model. A narrow jacket requires neighbor-aware arms for turns, vertical runs and exposed ends. Use the same face-neighbor and rear-port rules as the existing route lookup. Keep invalid physical branches visible while the readout reports **No cabled lamp**. The straight cable model covers the representative scene. [Current computer variants](../../src/main/resources/assets/mctechasc/blockstates/computer.json) · [Current cable model](../../src/main/resources/assets/mctechasc/models/block/cable.json)

## Representative scene to verify in game

Use the existing Creative playtest layout with no additional redstone power. Face the screen west, place one lamp directly north, and put a second lamp four blocks east with three face-connected cables in between.

1. Approach from the west at normal standing height. Identify the entrance at four blocks, then walk around and locate the rear socket. Check the item in a normal inventory slot. The pale frame and dark screen should read in all three views.
2. Enter and follow the paired floor marks with sound muted. At the bend, both marks should lead right with no seam or ambiguous branch. At the station, the wall and GUI should agree on **OFF** and **Lamp 4 blocks east**.
3. Close the GUI, flip the lever ON and press **Log out**. Both lamps should light. Cut the middle cable and wait for the eastern lamp to settle. The northern lamp should stay lit.
4. Re-enter the same room. Inspect the wall and open the panel. Read **ON** and **No cabled lamp** from text and shape with color removed. Close the panel. The handle should still be ON. With a second player at the base, also restore the cable while the panel is open and watch the cable row reconnect in place.
5. Restore the segment if needed. The distant lamp should follow the existing ON command. Flip the lever OFF inside and log out. Both lamps should go dark. Capture the two exterior angles, the lit bend and both GUI states at the client’s usual GUI scale.

The playtest record verifies the current mod’s behavior. The Blender views and GUI composites are prototype evidence. In-game checks remain for texture mipmapping, the inventory transform, bend lighting and live display updates. [Wayfinder visual review](https://github.com/MrHisReal/mc-tech-asc/issues/28)

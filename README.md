# Computer Upload

A NeoForge mod for Minecraft Java Edition 1.21.1. Place a computer in your base, step inside it, and use the lever inside to switch a redstone lamp back home.

## Build and install

Download the mod JAR from [GitHub Releases](https://github.com/MrHisReal/mc-tech-asc/releases).

Use a Java 21 JDK. Run `gradlew.bat build` on Windows or `./gradlew build` on macOS or Linux. Copy `build/libs/mctechasc-0.1.0.jar` into the `mods` folder of a Minecraft **1.21.1** instance with **NeoForge 21.1.217**. For multiplayer, install the same JAR on the server and each client.

## Aether

Open **Ingredients** in Creative to find Aether Matter, Aether Liquid, and Aether Gas. Each form has its own inventory icon and keeps its form in storage. [Icons and give commands](docs/aether/brief.md)

Place an **Aether Core** beside ordinary stone and use one Aether Matter on it. The front rail lights up and a stepped mint line marks the stone. Use the Core with an empty hand while the stone is still marked to cancel and recover your deposit.

When the stone folds, walk into its footprint to collect the Matter and Liquid. One mint square on the rail means the Core is waiting. Use one Matter, Liquid, or Gas to pay for another stone. The Core follows face-connected routes through stone and the spaces it cleared, starting with the nearest stones. Each placement reaches eight face steps. Move the Core closer to continue beyond that layer.

## Take a first visit

1. Find **Computer** in the **Redstone Blocks** creative tab, or use `/give @s mctechasc:computer`.
2. Place the computer and put a redstone lamp beside it. To control a distant lamp too, take **Cable** from the same tab. Start on the back of the computer, opposite its screen, and place a single run of face-touching cable blocks to the distant lamp. The computer also works on its own.
3. Use the front screen. Inside, follow the paired floor traces to the lit bend and turn right. The **Base lamp** display above the lever has two rows. **Lever** shows the commanded ON or OFF setting. **Cable** gives the cabled lamp’s direction and distance, or reads **No cabled lamp**. Use the display to inspect both rows, then select **Done** or press **Esc** to return to the wall.
4. Flip the lever to switch the lamps. Follow the traces back and press **Log out** to see the result. Break a cable segment to disconnect the distant lamp. Replace it to restore the current lever setting.

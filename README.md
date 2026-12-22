<p align="center">
  <img src="src/main/resources/assets/xorclient/icon.png" width="96" alt="XOR Client logo">
</p>

# XOR Client

XOR Client is a client-side Minecraft QoL mod for Fabric 1.21.11. It adds a clean, responsive in-game menu and a small set of optional player utilities that run entirely on the client.

## Features

- Responsive in-game menu with a live world background, list and grid module views, live search, and per-module settings. Hovering a module card shows its full description as a tooltip.
- The menu also opens from the **main menu** with the configured GUI key, no world needed, and it reopens on the tab you used last.
- **Combat** tab (alongside **Player**, **World**, **Misc** and **Settings**) with combat modules:
  - **AutoAttack** — automatically attacks when your crosshair is over an enemy. Settings: **Targets** (multi-select: **Players**, **Mobs**, **Animals**), **Attack non entity**, **Use item cooldown**, **Smart Crit**, **Attack mode** (**AttackInput** default or **AttackPacket**), **Shield Breaker**, **Range** (2.0–4.0, default 3.5), and **Keybind**. Range above 3 only extends reach in **AttackPacket** mode. **Smart Crit** (off by default) always waits for a fully charged attack and waits while you are still rising in the air; it replaces the **Use item cooldown** gate. Slimes and other hostiles that are not part of the vanilla monster class are attacked as well.
  - **Hitbox** — enlarges the effective hitbox of entities so they are easier to hit. Settings: **Width** and **Height** (minimum size in blocks, 0 means **Default**), **Targets** (multi-select: **Players**, **Mobs**, **Animals**), and **Keybind**.
  - **KeyPearl** — throws an ender pearl with a key press and returns to your original slot. Settings: **Mode** (**Legit** default or **Silent**), **Delay ticks** (1–10, default 1), **Throw Keybind**, and **Keybind**. **Silent** swaps and throws in the same tick, so the held slot never visibly changes.
  - **NoHitDelay** — removes the default invulnerability ticks between hits. The client side click delay is removed everywhere, the invulnerability of the hit entities is only removed on **singleplayer** or when you host a **LAN** world, on a normal server it changes nothing.
  - **JumpReset** — reduces knockback by timing a jump at the moment of impact. Settings: **Mode** (**Counter** default, **Explosions** or **Only sprinting**), **Chance** (0–100%, default 100%) and **Keybind**. **Counter** jumps on the second and fourth hit of a combo, **Explosions** jumps when an explosion knocks you back and **Only sprinting** jumps on every melee hit while you are sprinting.
  - **MaceSwap** — swaps to your mace when you hit an enemy, then returns to your original slot. Settings: **Mace Extend**, and **Keybind**. While you are falling it swaps to the **Density** mace (any mace if none has Density), on the ground it only swaps to a mace with the **Breach** enchantment. The original slot is restored after 5 ticks. **Mace Extend** also lets a click reach an enemy that is out of normal reach while you are falling: it needs a **spear** and a **mace** in the hotbar, briefly selects an empty slot, then the spear, then the mace and attacks the target.
  - **SpearLunge** — swaps to your spear and attacks to lunge forward, then returns to your original slot. Settings: **Delay ticks** (1–10, default 1), **Lunge with left click**, **Lunge Keybind** (default **G**), and **Keybind**. The **Lunge Keybind** performs the lunge while the module is on; with **Lunge with left click** the lunge rides on your own attack instead and the keybind row is greyed out; the **Keybind** only turns the module on and off.
- **World** tab with world modules:
  - **Bactro** — visual tweaks ported from [BactroMod](https://modrinth.com/mod/bactromod) by Bactrosaurus (LGPL-3.0-only, see `THIRD_PARTY.md`). Settings: **Boat Map**, **No Elder Guardian Overlay**, **No Fog**, **Fullbright**, **Item Scaling** with **Item Scale** (1–100%, default 100%), **Low Fire** with **Low Fire Offset** (-100..100), **Low Shield** with **Low Shield Offset** (-100..100), **No Pumpkin Blur**, **Totem Overlay** with **Totem Overlay Size** (1–100%, default 100%), and **Keybind**. Every option is off by default and only applies while the module is on.
  - **Highlights** — highlights the hitbox of the player you are looking at with an outline and a fill. Settings: only the **Keybind**. It draws the box of the **Hitbox** module, so the highlight follows its **Width**, **Height** and **Targets**.
- **Misc** tab with utility modules:
  - **AutoLibrarian** — trains a librarian villager until it sells the enchanted book you want. It replaces the lectern the villager works at until the wanted book shows up in its trade offers. Settings: **Books** (opens the book editor), **Lock in trade** (off by default, buys the book as soon as it appears), **Update books** (**Off**, **Remove** by default or **Price**), **Range** (1.0–6.0, default 5.0), **Face target** (**Off**, **Server-side** by default, **Client-side** or **Both**), **Attack swing** (**Off**, **Server-side** by default or **Client-side**), **Interact swing** (**Off**, **Server-side** by default or **Client-side**), **Repair mode** (0–100, default 1, **off** means no limit) and **Keybind**. It needs a **librarian** villager of level 1 that has no trade experience yet, the **lectern** that villager works at, a **lectern item** in your inventory and, preferably, an **axe** to break the lectern faster. It is never stored as enabled, it turns itself off when the world unloads and it turns itself off as soon as the wanted book is there. The new lectern is placed about three ticks after the old one was broken.
  - **FastPlace** — places blocks faster by removing the delay between placements. Settings: only the **Keybind**. Vanilla waits four ticks between two right click uses, this module removes that wait. Only blocks are affected, every other item keeps the vanilla delay.
  - **FastMine** — mines blocks faster by shortening the delay between breaks and boosting the break speed. Settings: **Break delay** (1–20, default 5, the slider shows **5 (Minecraft)** at that value), **Speed** (1–100, default 1, the slider shows **1x (Minecraft)** at that value) and **Keybind**. With the defaults the module changes nothing. Servers check the break time themselves, a vanilla server needs about 70% of the normal time to break a block, so a **Speed** above about 1.4 often makes blocks reappear on normal servers. The **Break delay** is not affected by that, it only changes how fast the client may start the next block.
- **Settings** tab with a **GUI** module offering three font options (**Minecraft** default, **JetBrains Mono**, and **Roboto Mono**), a **Draggable** toggle (on by default) and a configurable open/close keybind (default **Right Shift**). Font changes apply to the whole interface immediately. With **Draggable** on you can move the menu anywhere by dragging the logo area of the sidebar or the header row, and the position is remembered.
- **Keybind Notification** — on by default. Shows a notification above the hotbar when a module keybind turns a module on or off.
- **AntiHunger** — reduces or negates hunger loss, allowing you to sprint and perform actions longer.
- **AutoRespawn** — automatically respawns you after death, getting you back into action faster.
- **NoEntityInteract** — prevents interaction with entities you don't want to click, like armor stands during combat. Modes: Only blocks, Only pickaxe, Ignore sword, Ignore axe.
- **NoJumpDelay** — removes the jump delay while there is a block above your head. Settings: only the **Keybind**. Vanilla makes you wait ten ticks between two jumps while the jump key is held, under a low ceiling this module removes that wait. In open space it changes nothing.
- **NoRotate** — prevents the server from forcing your view rotation.
- **XCarry** — allows you to carry items in your 2x2 crafting grid, expanding inventory space.
- Every module has a **Keybind** setting that toggles it (the **GUI** module's Keybind opens/closes the GUI instead and never toggles the module). Modules can also have extra keybinds with their own action, like the **SpearLunge** lunge key.
- Pressing a module's **Keybind** shows its new state above the hotbar, for example `AutoAttack: ON`, with **ON** in green and **OFF** in red. The **Keybind Notification** module controls this and is on by default.
- The **GUI** module turns on automatically when the GUI opens and off when it closes, so the selected font always applies while the GUI is open.
- Config is saved automatically to `config/xorclient.json` (enabled states, modes, keybinds, numbers, multi-select targets, the wanted books of the **AutoLibrarian**, the last used tab and the menu position).
- Works on desktop and mobile launchers, including PojavLauncher and Zalith.

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) for Minecraft 1.21.11.
2. Install [Fabric API](https://modrinth.com/mod/fabric-api) into your `mods` folder.
3. Download **XORClient.jar** from the [latest release](https://github.com/AmoxicillinMediaTek/xor-client/releases/latest) (or the **XOR-Client** artifact of the latest [Actions run](https://github.com/AmoxicillinMediaTek/xor-client/actions)) and drop it into your `mods` folder.
4. Launch the game.

## Usage

Press **Right Shift** while in a world to open the GUI. The same key opens it from the **main menu**, no world needed. **Right Shift** or **Escape** closes it. Right Shift is the default key; change it in **Settings > GUI > Keybind** (press Escape while binding to reset it to Right Shift). The GUI reopens on the tab you used last.

XOR Client takes that key first: the press that opens the GUI is not passed on, so another client that uses the same key cannot steal it. Pressing the key again while the XOR GUI is open closes it **and** lets the press through, so the other client can open its own GUI. **Escape** closes the XOR GUI without giving the key to anyone.

The **GUI** module is on while the GUI is open and turns off when the GUI closes. Turning the **GUI** module off while the GUI is open closes it right away, and the configured open/close key still works regardless of the module state; opening the GUI again turns the module back on. Close the GUI by pressing **Right Shift**, **Escape**, or by opening another screen.

- Left click a module card to toggle it.
- Right click a module card, or click its sliders button, to open its settings.
- Settings pages with more rows than fit can be scrolled with the mouse wheel or dragged.
- The **Books** row of the **AutoLibrarian** opens its own page. **Add** opens a list of every enchantment of the game, one small chip per level, and a chip that is filled adds that book to the wanted list or removes it again. Every wanted book shows the highest price you are willing to pay, changed with **-** and **+**, and **X** removes the book. **Reset** restores the default list and asks **Sure?** before it does.
- Type anywhere to search modules. Backspace deletes.
- Drag the list or scrollbar (or use the mouse wheel) to scroll.

## Building

The project builds automatically on GitHub Actions; the jar is uploaded as the `XOR-Client` artifact. To build locally with Java 21, run `./gradlew build`.

## License

MIT

The **Bactro** module and its mixins are derived from BactroMod by Bactrosaurus and are
licensed under LGPL-3.0-only; see `THIRD_PARTY.md` and `LICENSE-LGPL-3.0.txt`.

The idea for the **AutoLibrarian** module comes from the AutoLibrarian module of
[Wurst Client](https://github.com/WurstClient/Wurst), which is licensed under GPL-3.0.
The behavior was re-implemented from scratch for XOR Client, no code was copied.

The XOR Client GUI defaults to the vanilla Minecraft font and optionally bundles:

- **JetBrains Mono** Bold — SIL Open Font License 1.1; see `src/main/resources/assets/xorclient/font/OFL.txt`.
- **Roboto Mono** Bold — Apache License 2.0; see `src/main/resources/assets/xorclient/font/LICENSE-RobotoMono.txt`.

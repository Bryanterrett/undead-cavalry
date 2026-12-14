# Undead Cavalry

A Minecraft **26.4 (Fabric)** mod that overhauls skeleton horse traps into a full cavalry boss encounter led by the **Undead King** *(see branch `main` / release `v1.0.0` for Minecraft 26.1)*.

## Download & Install

1. Install **Fabric Loader 0.20.1+** for **Minecraft 26.4** (requires **Java 25**).
2. Download **Fabric API `0.169.4+26.4`** (or newer for 26.4) and place it in your `mods` folder.
3. Download **`undead-cavalry-1.0.0+mc26.4.jar`** from the [Releases](../../releases/latest) page and place it in your `mods` folder (install on both the server and all clients).

## Encounter & Mechanics

Skeleton horse traps unleash **six mounted skeletons** sharing a red **Undead Cavalry** boss bar (190 HP total):
- **1 Undead King** (40 HP) wearing the **Commander's Crown** and wielding the **Netherite Bow**.
- **3 Bow Escorts** (30 HP each) armed with enchanted bows.
- **2 Spear Escorts** (30 HP each) armed with enchanted Iron Spears that charge and joust from horseback.

### Undead King Immunity
Just like the Creaking, the **Undead King is immune to damage while any escort skeleton is still alive**. Hitting him deflects the attack and sends glowing particle trails linking him directly to every surviving escort. Once all five escorts are defeated, his protection shatters and he can be killed.

### Rewards
Defeating the Undead King (with mob drops enabled) guarantees three drops for player-credited kills:
- **Commander's Crown**: Unbreakable Protection V golden helmet with a custom Gold Diamond crown sprite (consistent across inventory, hotbar, held hand, and worn character model) that still satisfies Piglin gold armor checks.
- **Netherite Bow**: Custom-modeled bow preserving the trap's enchantments.
- **Radiance Smithing Template**: Applies the glowing **Radiance** armor trim using **Glowstone Dust** (gold) or **Redstone** (red). Trimmed armor glows full-bright in the dark and emits level-7 block light around the wearer.

## Testing In-Game

- Run `/undeadcavalry spawn` (requires operator level 2, difficulty Easy/Normal/Hard) to trigger the encounter at your position, or summon a natural trap with `/summon minecraft:skeleton_horse ~15 ~ ~ {SkeletonTrap:1b}`.
- To test Radiance trims in Creative, grab `undead-cavalry:radiance_smithing_template` from Ingredients and apply it at a Smithing Table with Glowstone Dust or Redstone.

## Build from Source

Requires **Java 25**:
- Build mod JAR and run server GameTests: `.\gradlew.bat build`
- Run client locally: `.\gradlew.bat runClient`
- Run client visual GameTest: `.\gradlew.bat -PclientTest runClientGameTest`

## License

CC0-1.0

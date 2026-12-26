---
navigation:
  title: Compact Miner
  icon: infinity_nexus_miner:compact_miner
  position: 301
categories:
  - machines
item_ids:
  - infinity_nexus_miner:compact_miner
---

# Compact Miner

Welcome to the **Infinity Nexus Compact Miner** guide! This compact version of the miner is designed for efficient ore extraction in a smaller footprint.

Unlike its larger counterpart, the Compact Miner works with a **Data Core** that stores and manages the ores to be mined. The Data Core must be filled with ores before the Compact Miner can begin its work.

## Key Features

- **Data Core Integration**: The Compact Miner relies on a Data Core to know which ores to mine.
- **Compact Design**: Fits in a smaller space while maintaining efficient mining capabilities.
- **Upgrade Compatible**: Supports various upgrades to enhance performance.
- **Auto-Output**: Automatically outputs mined items into the output slots.

## Interface

![Gui](assets/compact_miner_gui.png)

### Interface Elements:
- **[A] Output Slots (9 slots)**: Mined resources are placed here.
- **[B] Upgrade Slots (4 slots)**: Insert upgrades to enhance the miner's capabilities.
- **[C] Component Slot**: Insert machine components to determine the miner's tier.
- **[D] Data Core Slot**: Insert a Data Core containing registered ores.
- **[E] Fortune Slot**: Insert enchanted tools/books to apply fortune effects.
- **[F] Information Panel**: Displays current status, energy, and mining progress.

## How It Works

1. **Data Core**: Fill a Data Core with ores by right-clicking on ore blocks.
2. **Insert Data Core**: Place the filled Data Core into the designated slot.
3. **Add Component**: Insert a machine component to set the miner's tier.
4. **Provide Energy**: The Compact Miner requires energy to operate.
5. **Start Mining**: The miner will automatically begin extracting ores from the Data Core's registered list.

## Energy Consumption

The energy cost scales with the miner's tier and installed upgrades:

- **Base Cost**: Increases with machine level
- **Speed Upgrades**: Increase energy consumption
- **Strength Upgrades**: Add a flat energy cost increase

## Tiers

The Compact Miner's tier is determined by the component installed.

## Upgrades

The Compact Miner can be enhanced with the following upgrades:

- **<ItemImage id="infinity_nexus_core:speed_upgrade" /> Speed Upgrade:** Increases mining speed.
- **<ItemImage id="infinity_nexus_core:strength_upgrade" /> Strength Upgrade:** Improves energy efficiency.
- **<ItemImage id="infinity_nexus_core:muffler_upgrade" /> Muffler Upgrade:** Disables mining sound.
- **<ItemImage id="infinity_nexus_core:pusher_upgrade" /> Pusher Upgrade:** Ejects items to the miner's upper inventories.

## Data Core

The Data Core is essential for the Compact Miner to function:

- **Registering Ores**: Right-click on any ore block with the Data Core to register it.
- **Mining Progress**: Each registered ore tracks its mining progress.
- **Completion**: Ores are only mined once they reach 100% completion.
- **Random Selection**: The Compact Miner randomly selects from completed ores.

## Crafting Recipe

To craft the Compact Miner, use the following recipe:

<RecipeFor id="infinity_nexus_miner:compact_miner" />

## Related Pages

- [Data Core](data_core.md)
- [Miner](miner.md)
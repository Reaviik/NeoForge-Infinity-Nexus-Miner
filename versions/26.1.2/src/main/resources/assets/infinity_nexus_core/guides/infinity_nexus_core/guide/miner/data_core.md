---
navigation:
  title: Data Core
  icon: infinity_nexus_miner:data_core
  position: 302
categories:
  - items
item_ids:
  - infinity_nexus_miner:data_core
---

# Data Core

The **Data Core** is an essential item for the Compact Miner, storing and managing the ores it can mine. It serves as a portable database of registered ores and their mining progress.

## Features

- **Ore Registration**: Register ores by right-clicking on them.
- **Progress Tracking**: Each ore tracks mining progress toward completion.
- **Storage Capacity**: Can store up to 9 different ores.
- **Visual Feedback**: Shows mining progress in tooltips.
- **Glowing Effect**: Glows when ores are registered.

## Registration

To register an ore:

1. Hold the Data Core in your hand
2. Right-click on any ore block
3. The ore will be added to the Data Core's database

Messages will appear in chat confirming the registration or indicating if there's no space available.

## Tooltip Information

The Data Core provides detailed information in its tooltip:

### Compact View (Default)
- Number of registered ores / maximum slots
- Number of completed ores
- Total mined count

### Expanded View (Hold Shift)
- Full list of registered ores
- Progress bars for each ore (█░░░░░░░░░ = 0-10%)
- Checkmark (✅) for completed ores
- Color-coded progress bars:
    - Green (█): Completed progress
    - White (░): Remaining progress

## Progress Bars

The Data Core uses a visual progress bar system:

❎ [██████░░░░] 60%

- Each bar represents 10% progress
- Green blocks indicate completed progress
- White blocks indicate remaining progress
- Ores reach 100% completion when fully mined

## Ores List

Registered ores are displayed in order of mining count (highest first):

✅ Iron Ore [██████████] 100%  
❎ Gold Ore [██████░░░░] 60%  
❎ Diamond [████░░░░░░] 40%

## Compact Miner Integration

The Data Core is used exclusively with the Compact Miner:

1. Insert into the Compact Miner's Data Core slot
2. The miner will only mine ores marked as complete
3. Ores are randomly selected from the completed list
4. Mining progress updates automatically

## Usage Tips

- **Complete Ores First**: Register ores one at a time for faster completion
- **Prioritize**: Register valuable ores first
- **Check Progress**: Hold Shift to view detailed progress

## Crafting Recipe

To craft a Data Core, use the following recipe:

<RecipeFor id="infinity_nexus_miner:data_core" />

## Related Pages

- [Compact Miner](compact_miner.md)
- [Miner](miner.md)
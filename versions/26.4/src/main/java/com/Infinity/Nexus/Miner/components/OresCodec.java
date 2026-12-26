package com.Infinity.Nexus.Miner.components;

import com.Infinity.Nexus.Miner.config.Config;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

import java.util.*;

public class OresCodec {

    public static final int MAX_PROGRESS = Config.max_core_data_ores;

    // ============ RECORD PRINCIPAL ============
    public record OreData(Identifier blockId,
                          int minedCount,
                          long lastMined) {


        public static final Codec<OreData> CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        Identifier.CODEC.fieldOf("block").forGetter(OreData::blockId),
                        Codec.INT.fieldOf("mined").forGetter(OreData::minedCount),
                        Codec.LONG.fieldOf("last_mined").forGetter(OreData::lastMined)
                ).apply(instance, OreData::new)
        );

        public OreData(Block block) {
            this(
                    BuiltInRegistries.BLOCK.getKey(block),
                    0,
                    System.currentTimeMillis()
            );
        }

        public OreData incrementMined() {
            return new OreData(
                    this.blockId,
                    Math.min(this.minedCount + 1, MAX_PROGRESS),
                    System.currentTimeMillis()
            );
        }

        public boolean isComplete() {
            return minedCount >= MAX_PROGRESS;
        }

        public float getProgress() {
            return (float) minedCount / MAX_PROGRESS;
        }

        public String getProgressText() {
            return String.format("%d/%d", minedCount, MAX_PROGRESS);
        }
    }

    // ============ CONTAINER PRINCIPAL ============
    public record OresContainer(Map<Identifier, OreData> ores,
                                int maxSlots,
                                int totalMined) {

        public static final Codec<OresContainer> CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        Codec.unboundedMap(Identifier.CODEC, OreData.CODEC)
                                .fieldOf("ores").forGetter(OresContainer::ores),
                        Codec.INT.fieldOf("max_slots").forGetter(OresContainer::maxSlots),
                        Codec.INT.fieldOf("total_mined").forGetter(OresContainer::totalMined)
                ).apply(instance, OresContainer::new)
        );

        public static OresContainer empty() {
            return new OresContainer(new LinkedHashMap<>(), 16, 0);
        }

        public OresContainer registerOre(Block block) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);

            if (ores.containsKey(id)) {
                return this;
            }

            if (ores.size() < maxSlots) {
                Map<Identifier, OreData> newMap = new LinkedHashMap<>(ores);
                newMap.put(id, new OreData(block));
                return new OresContainer(newMap, maxSlots, totalMined);
            }

            return this;
        }

        public OresContainer addOre(Block block) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);

            if (ores.containsKey(id)) {
                OreData existing = ores.get(id);
                Map<Identifier, OreData> newMap = new LinkedHashMap<>(ores);
                newMap.put(id, existing.incrementMined());
                return new OresContainer(newMap, maxSlots, totalMined + 1);
            }

            if (ores.size() < maxSlots) {
                Map<Identifier, OreData> newMap = new LinkedHashMap<>(ores);
                OreData newData = new OreData(block);
                newMap.put(id, newData.incrementMined());
                return new OresContainer(newMap, maxSlots, totalMined + 1);
            }

            return this;
        }

        public OresContainer removeOre(Identifier id) {
            Map<Identifier, OreData> newMap = new LinkedHashMap<>(ores);
            newMap.remove(id);
            return new OresContainer(newMap, maxSlots, totalMined);
        }

        // Seleciona um minério COMPLETO aleatório
        public Optional<Identifier> selectRandomComplete() {
            List<Identifier> completeOres = ores.entrySet().stream()
                    .filter(entry -> entry.getValue().isComplete())
                    .map(Map.Entry::getKey)
                    .toList();

            if (completeOres.isEmpty()) return Optional.empty();

            Random random = new Random();
            return Optional.of(completeOres.get(random.nextInt(completeOres.size())));
        }

        // Obtém a lista de minérios completos para renderização
        public List<OreData> getCompleteOres() {
            return ores.values().stream()
                    .filter(OreData::isComplete)
                    .sorted((a, b) -> b.minedCount() - a.minedCount())
                    .toList();
        }

        // Seleciona o minério menos minerado (balanceamento)
        public Optional<Identifier> selectLeastMined() {
            if (ores.isEmpty()) return Optional.empty();

            return ores.entrySet().stream()
                    .min(Comparator.comparingInt(e -> e.getValue().minedCount()))
                    .map(Map.Entry::getKey);
        }

        public String getStats() {
            long completeCount = ores.values().stream().filter(OreData::isComplete).count();
            return String.format(
                    "Total: %d | Minérios: %d/%d | Completos: %d",
                    totalMined,
                    ores.size(),
                    maxSlots,
                    completeCount
            );
        }
    }
}
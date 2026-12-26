package com.Infinity.Nexus.Miner.components;

import com.Infinity.Nexus.Core.InfinityNexusCore;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.UnaryOperator;

public class MinerDataComponents {

    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENT_TYPES =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, InfinityNexusCore.MOD_ID);

    // Componente para o DataCore
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<OresCodec.OresContainer>> DATA_CORE_ORES =
            register("data_core_ores",
                    builder -> builder.persistent(OresCodec.OresContainer.CODEC)
            );

    private static <T> DeferredHolder<DataComponentType<?>, DataComponentType<T>> register(
            String name,
            UnaryOperator<DataComponentType.Builder<T>> builderOperator) {
        return DATA_COMPONENT_TYPES.register(name,
                () -> builderOperator.apply(DataComponentType.builder()).build()
        );
    }

    // Helper para acessar o componente
    public static OresCodec.OresContainer getOres(ItemStack stack) {
        return stack.getOrDefault(DATA_CORE_ORES.get(), OresCodec.OresContainer.empty());
    }

    // Helper para salvar o componente
    public static void setOres(ItemStack stack, OresCodec.OresContainer container) {
        stack.set(DATA_CORE_ORES.get(), container);
    }
}
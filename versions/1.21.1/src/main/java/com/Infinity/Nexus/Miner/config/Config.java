package com.Infinity.Nexus.Miner.config;

import com.Infinity.Nexus.Miner.InfinityNexusMiner;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

@EventBusSubscriber(modid = InfinityNexusMiner.MOD_ID)
public class Config
{
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    private static final ModConfigSpec.BooleanValue MINER_MINE_COST_COMPONENT_DURABILITY = BUILDER
            .comment("Define ao minerar o componente de perderá durabilidade (se o componente não for um item duravel ele será consumido)")
            .define("miner_mining_cost_component_durability", false);

    private static final ModConfigSpec.IntValue MAX_FORTUNE_LEVEL = BUILDER.comment("Define o nivel maximo de fortuna da Mineradora").defineInRange("max_fortune_level", 9, 1, 255);
    private static final ModConfigSpec.IntValue MINER_ENERGY = BUILDER.comment("Define a quantidade de energia que a Mineradora vai armazenar").defineInRange("miner_energy_capacity", 150000, 1, Integer.MAX_VALUE);
    private static final ModConfigSpec.IntValue MINER_ENERGY_TRANSFER = BUILDER.comment("Define a quantidade de energia que a Mineradora vai transferir").defineInRange("miner_energy_transfer", 100000, 1, Integer.MAX_VALUE);
    private static final ModConfigSpec.IntValue MINER_FUEL_MULTIPLIER = BUILDER.comment("Define o valor que a Mineradora vai multiplicar a geração de combustível. Ex: Carvão == 1600 * miner_fuel_multiplier = Energia que um caravão vai gerar").defineInRange("miner_fuel_multiplier", 5, 1, Integer.MAX_VALUE);

    private static final ModConfigSpec.IntValue ENERGY_PER_OPERATION_BASE  = BUILDER.comment("Define a quantidade de energia que a Mineradora consumirá por operação (a base para os calculos)").defineInRange("miner_energy_per_operation", 100, 1, Integer.MAX_VALUE);
    private static final ModConfigSpec.BooleanValue CAN_BE_USER_SILK_TOUCH  = BUILDER.comment("Define a se a Mineradora pode ou não pegar minerios com Toque Suave").define("miner_can_be_use_silk_touch", false);

    public static final ModConfigSpec SPEC = BUILDER.build();


    public static int max_fortune_level;

    public static int miner_energy_capacity;
    public static int miner_energy_transfer;
    public static int miner_fuel_multiplier;
    public static boolean miner_mining_cost_component_durability;

    public static int energy_per_operation_base;
    public static boolean miner_can_be_use_silk_touch;


    @SubscribeEvent
    static void onLoad(final ModConfigEvent event)
    {
        max_fortune_level = MAX_FORTUNE_LEVEL.get();

        miner_energy_capacity = MINER_ENERGY.get();
        miner_energy_transfer = MINER_ENERGY_TRANSFER.get();
        miner_fuel_multiplier = MINER_FUEL_MULTIPLIER.get();

        miner_mining_cost_component_durability = MINER_MINE_COST_COMPONENT_DURABILITY.get();

        energy_per_operation_base = ENERGY_PER_OPERATION_BASE.get();
        miner_can_be_use_silk_touch = CAN_BE_USER_SILK_TOUCH.get();
    }
}

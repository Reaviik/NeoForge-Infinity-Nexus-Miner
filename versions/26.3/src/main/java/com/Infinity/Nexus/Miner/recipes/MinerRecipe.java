package com.Infinity.Nexus.Miner.recipes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

public record MinerRecipe(Integer energy, Ingredient tier, Boolean fortune, Ingredient inputItem, ItemStackTemplate resultTemplate)
        implements Recipe<MinerRecipeInput> {

    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        list.add(inputItem);
        return list;
    }

    @Override
    public boolean matches(MinerRecipeInput minerRecipeInput, Level level) {
        if (level.isClientSide()) {
            return false;
        }
        return inputItem.test(minerRecipeInput.getItem(0));
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public ItemStack assemble(MinerRecipeInput minerRecipeInput) {
        ItemStack result = resultTemplate.create();
        // Opcional: manter a quantidade do item de entrada
        if (minerRecipeInput != null) {
            result.setCount(minerRecipeInput.getItem(0).getCount());
        }
        return result;
    }

    @Override
    public RecipeSerializer<? extends Recipe<MinerRecipeInput>> getSerializer() {
        return ModRecipes.MINER_RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<? extends Recipe<MinerRecipeInput>> getType() {
        return ModRecipes.MINER_RECIPE_TYPE.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.create(inputItem);
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }

    public Ingredient getIngredient() {
        return inputItem;
    }

    public ItemStack getResultItem() {
        return resultTemplate.create();
    }

    public Boolean getFortune() {
        return fortune;
    }

    public Integer getEnergy() {
        return energy;
    }

    public Ingredient getTier() {
        return tier;
    }

    public ItemStackTemplate getResultTemplate() {
        return resultTemplate;
    }

    public static final MapCodec<MinerRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.INT.fieldOf("energy").forGetter(MinerRecipe::getEnergy),
                    Ingredient.CODEC.fieldOf("level").forGetter(MinerRecipe::getTier),
                    Codec.BOOL.fieldOf("fortune").forGetter(MinerRecipe::getFortune),
                    Ingredient.CODEC.fieldOf("ingredient").forGetter(MinerRecipe::getIngredient),
                    ItemStackTemplate.CODEC.fieldOf("output").forGetter(MinerRecipe::getResultTemplate)
            ).apply(instance, MinerRecipe::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, MinerRecipe> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.INT, MinerRecipe::getEnergy,
                    Ingredient.CONTENTS_STREAM_CODEC, MinerRecipe::getTier,
                    ByteBufCodecs.BOOL, MinerRecipe::getFortune,
                    Ingredient.CONTENTS_STREAM_CODEC, MinerRecipe::getIngredient,
                    ItemStackTemplate.STREAM_CODEC, MinerRecipe::getResultTemplate,
                    MinerRecipe::new
            );

    public static final RecipeSerializer<MinerRecipe> SERIALIZER =
            new RecipeSerializer<>(CODEC, STREAM_CODEC);
}
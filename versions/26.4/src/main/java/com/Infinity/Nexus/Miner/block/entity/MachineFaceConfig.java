package com.Infinity.Nexus.Miner.block.entity;

import com.Infinity.Nexus.Core.itemStackHandler.RestrictedItemStackHandler;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Configuração central de faces estilo Fornalha para todas as máquinas.
 *
 * Regras (itens):
 * - Inserção via automação (hopper, cabos, pipes): INPUT + UPGRADE + COMPONENT,
 *   de QUALQUER lado, mas sempre no slot correto (canPlaceItem valida o tipo:
 *   upgrade só entra em slot de upgrade, componente só em slot de componente).
 * - Extração via automação: somente OUTPUT, por baixo e pelos lados.
 *   Nunca pelo UP e nunca de slots de input/upgrade/componente.
 *
 * Por que isso é necessário:
 * - VanillaContainerWrapper/WorldlyContainerWrapper NÃO chamam insertItem/extractItem
 *   com fromAutomation; eles manipulam o Container direto e só respeitam
 *   getSlotsForFace + canPlaceItemThroughFace + canTakeItemThroughFace + canPlaceItem.
 *
 * IMPORTANTE para inserts internos (craft, enchimento de baldes, etc.):
 * - Lógica interna usa fromAutomation=false e deve SEMPRE poder inserir nos slots
 *   de output. Nunca bloqueie incondicionalmente um slot no insertItem; bloqueie
 *   apenas quando fromAutomation==true.
 *
 * Energia / Fluido:
 * - Consumo (máquinas): insert-only (cabos não drenam).
 * - Produção (gerador/solar, fluidos produzidos): extract-only (cabos não injetam).
 * - Armazenamento (battery/tank): ambos.
 */
public final class MachineFaceConfig {
    private MachineFaceConfig() {}

    public static int[] concat(int[] a, int[] b) {
        if (a == null || a.length == 0) return b == null ? new int[0] : b.clone();
        if (b == null || b.length == 0) return a.clone();
        int[] out = new int[a.length + b.length];
        System.arraycopy(a, 0, out, 0, a.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }

    public static boolean contains(int[] arr, int slot) {
        if (arr == null) return false;
        for (int s : arr) if (s == slot) return true;
        return false;
    }

    /**
     * Expõe faces: UP=inseríveis, DOWN=outputs+inseríveis, laterais=inseríveis+outputs.
     *
     * @param insertables slots que automação pode PREENCHER (inputs + upgrades +
     *                    componentes). Entram de qualquer lado, sempre no slot correto
     *                    (canPlaceItem valida o tipo do item).
     * @param outputs     slots que automação pode ESVAZIAR. Saem por baixo e pelos
     *                    lados, nunca por cima.
     * Deve ser chamado no construtor da BE, após o itemHandler existir.
     */
    public static void configure(RestrictedItemStackHandler handler, int[] insertables, int[] outputs) {
        int[] in = insertables == null ? new int[0] : insertables.clone();
        int[] out = outputs == null ? new int[0] : outputs.clone();
        int[] both = concat(in, out);
        handler.setSlotsForFace(Direction.UP, in);
        handler.setSlotsForFace(Direction.DOWN, both);
        handler.setSlotsForFace(Direction.NORTH, both);
        handler.setSlotsForFace(Direction.SOUTH, both);
        handler.setSlotsForFace(Direction.EAST, both);
        handler.setSlotsForFace(Direction.WEST, both);
    }

    /** Automação só insere em slots inseríveis (input/upgrade/componente). OUTPUT nunca. */
    public static boolean canInsertThroughFace(int slot, int[] insertables) {
        return contains(insertables, slot);
    }

    /**
     * Automação só extrai de OUTPUT e nunca pelo UP (fornalha: saída por baixo/lados).
     * UP sempre bloqueado para extração, mesmo que o slot seja OUTPUT.
     */
    public static boolean canExtractThroughFace(int slot, int[] outputs, Direction dir) {
        if (dir == Direction.UP) return false;
        return contains(outputs, slot);
    }

    // ------------------------------------------------------------------
    // Energia
    // ------------------------------------------------------------------

    /** Permite inserir, bloqueia extrair (máquinas consumidoras). */
    public static EnergyHandler insertOnly(EnergyHandler inner) {
        if (inner == null) return null;
        return new EnergyHandler() {
            @Override public long getAmountAsLong() { return inner.getAmountAsLong(); }
            @Override public long getCapacityAsLong() { return inner.getCapacityAsLong(); }
            @Override public int insert(int amount, TransactionContext tx) { return inner.insert(amount, tx); }
            @Override public int extract(int amount, TransactionContext tx) { return 0; }
        };
    }

    /** Permite extrair, bloqueia inserir (geradores / produtores). */
    public static EnergyHandler extractOnly(EnergyHandler inner) {
        if (inner == null) return null;
        return new EnergyHandler() {
            @Override public long getAmountAsLong() { return inner.getAmountAsLong(); }
            @Override public long getCapacityAsLong() { return inner.getCapacityAsLong(); }
            @Override public int insert(int amount, TransactionContext tx) { return 0; }
            @Override public int extract(int amount, TransactionContext tx) { return inner.extract(amount, tx); }
        };
    }

    // ------------------------------------------------------------------
    // Fluido
    // ------------------------------------------------------------------

    /** Wrapper de fluido que bloqueia inserção (só extract). */
    public static FluidStacksResourceHandler extractOnlyFluid(FluidStacksResourceHandler inner) {
        if (inner == null) return null;
        return new FluidStacksResourceHandler(inner.copyToList().size(), (int) inner.getCapacityAsLong(0, inner.getResource(0))) {
            @Override
            protected void onContentsChanged(int slot, FluidStack stack) {
            }
            @Override
            public boolean isValid(int slot, FluidResource resource) {
                return inner.isValid(slot, resource);
            }
            @Override
            public int insert(int slot, FluidResource resource, int amount, TransactionContext tx) {
                return 0;
            }
            @Override
            public int extract(int slot, FluidResource resource, int amount, TransactionContext tx) {
                return inner.extract(slot, resource, amount, tx);
            }
            @Override
            public FluidResource getResource(int index) { return inner.getResource(index); }
            @Override
            public long getAmountAsLong(int index) { return inner.getAmountAsLong(index); }
            @Override
            public long getCapacityAsLong(int index, FluidResource resource) { return inner.getCapacityAsLong(index, resource); }
        };
    }

    /** Wrapper de fluido que bloqueia extração (só insert). */
    public static FluidStacksResourceHandler insertOnlyFluid(FluidStacksResourceHandler inner) {
        if (inner == null) return null;
        return new FluidStacksResourceHandler(inner.copyToList().size(), (int) inner.getCapacityAsLong(0, inner.getResource(0))) {
            @Override
            protected void onContentsChanged(int slot, FluidStack stack) {
            }
            @Override
            public boolean isValid(int slot, FluidResource resource) {
                return inner.isValid(slot, resource);
            }
            @Override
            public int insert(int slot, FluidResource resource, int amount, TransactionContext tx) {
                return inner.insert(slot, resource, amount, tx);
            }
            @Override
            public int extract(int slot, FluidResource resource, int amount, TransactionContext tx) {
                return 0;
            }
            @Override
            public FluidResource getResource(int index) { return inner.getResource(index); }
            @Override
            public long getAmountAsLong(int index) { return inner.getAmountAsLong(index); }
            @Override
            public long getCapacityAsLong(int index, FluidResource resource) { return inner.getCapacityAsLong(index, resource); }
        };
    }

    /** Helper para GUI/manual: valida se o stack pode ir para automação (não é upgrade/component). */
    public static boolean isAutomationInsertAllowed(int slot, ItemStack stack, int[] inputs) {
        return contains(inputs, slot);
    }
}

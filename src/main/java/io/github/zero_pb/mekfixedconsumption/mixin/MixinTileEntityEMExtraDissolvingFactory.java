package io.github.zero_pb.mekfixedconsumption.mixin;

import java.util.function.LongSupplier;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import io.github.masyumero.emextras.common.integration.mekaf.tile.factory.TileEntityEMExtraDissolvingFactory;

import mekanism.api.recipes.ChemicalDissolutionRecipe;
import mekanism.api.recipes.cache.CachedRecipe;

import io.github.zero_pb.mekfixedconsumption.Config;
import io.github.zero_pb.mekfixedconsumption.DeterministicUsage;

/**
 * Evolved Mekanism Extras' dissolving factories hard-code a Poisson
 * draw as the cached recipe's gas usage supplier, like the base
 * dissolution chamber. This replaces it with an even-spread
 * deterministic supplier per factory lane, so every operation
 * consumes exactly the nominal total.
 *
 * <p>The lane index is handed over through a field set at the head
 * of createNewCachedRecipe, because @ModifyArg handlers cannot
 * capture the enclosing method's arguments at a constructor
 * invocation point.</p>
 */
@Mixin(value = TileEntityEMExtraDissolvingFactory.class, remap = false)
public abstract class MixinTileEntityEMExtraDissolvingFactory {

    @Unique
    private int mekfixedconsumption$currentProcess;

    @Inject(
            method = "createNewCachedRecipe(Lmekanism/api/recipes/ChemicalDissolutionRecipe;I)Lmekanism/api/recipes/cache/CachedRecipe;",
            at = @At("HEAD"),
            remap = false)
    private void mekfixedconsumption$captureProcess(ChemicalDissolutionRecipe recipe, int process,
            CallbackInfoReturnable<CachedRecipe> cir) {
        mekfixedconsumption$currentProcess = process;
    }

    @ModifyArg(
            method = "createNewCachedRecipe(Lmekanism/api/recipes/ChemicalDissolutionRecipe;I)Lmekanism/api/recipes/cache/CachedRecipe;",
            at = @At(value = "INVOKE", target = "Lmekanism/api/recipes/cache/ChemicalDissolutionCachedRecipe;<init>(Lmekanism/api/recipes/ChemicalDissolutionRecipe;Ljava/util/function/BooleanSupplier;Lmekanism/api/recipes/inputs/IInputHandler;Lmekanism/api/recipes/inputs/ILongInputHandler;Ljava/util/function/LongSupplier;Lmekanism/api/recipes/outputs/BoxedChemicalOutputHandler;)V"),
            index = 4,
            remap = false)
    private LongSupplier mekfixedconsumption$deterministicUsage(LongSupplier original) {
        if (!Config.EVOLVED_MEKANISM_EXTRAS.get()) {
            return original;
        }
        TileEntityEMExtraDissolvingFactory tile = (TileEntityEMExtraDissolvingFactory) (Object) this;
        int process = mekfixedconsumption$currentProcess;
        return () -> DeterministicUsage.factoryDissolutionDraw(tile, tile.getTicksRequired(), tile.getSavedOperatingTicks(process));
    }
}

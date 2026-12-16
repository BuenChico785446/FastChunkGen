package com.misanthropy.fastchunkgen.opts.chunk_access.mixin.region_redirect;

import com.misanthropy.fastchunkgen.opts.chunk_access.common.CurrentWorldGenState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Mods reading the Level during worldgen would hit Level#getChunk's FULL LevelChunk cast on ProtoChunks.
@Mixin(Level.class)
public abstract class MixinLevel {

    @Inject(method = "getBlockState", at = @At("HEAD"), cancellable = true)
    private void fcg$redirectBlockStateToRegion(BlockPos pos, CallbackInfoReturnable<BlockState> cir) {
        final WorldGenRegion region = fcg$regionFor(pos);
        if (region != null) {
            cir.setReturnValue(region.getBlockState(pos));
        }
    }

    @Inject(method = "getFluidState", at = @At("HEAD"), cancellable = true)
    private void fcg$redirectFluidStateToRegion(BlockPos pos, CallbackInfoReturnable<FluidState> cir) {
        final WorldGenRegion region = fcg$regionFor(pos);
        if (region != null) {
            cir.setReturnValue(region.getFluidState(pos));
        }
    }

    @Unique
    @Nullable
    private WorldGenRegion fcg$regionFor(BlockPos pos) {
        final WorldGenRegion region = CurrentWorldGenState.getCurrentRegion();
        if (region == null) return null;
        if (!((Object) this instanceof ServerLevel serverLevel)) return null;
        if (region.getLevel() != serverLevel) return null;
        if (serverLevel.getServer().isSameThread()) return null;
        if (!region.hasChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ())))
            return null;
        return region;
    }

}

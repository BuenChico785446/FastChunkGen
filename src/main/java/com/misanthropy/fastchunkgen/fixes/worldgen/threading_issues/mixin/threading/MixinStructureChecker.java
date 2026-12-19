package com.misanthropy.fastchunkgen.fixes.worldgen.threading_issues.mixin.threading;

import it.unimi.dsi.fastutil.longs.Long2BooleanFunction;
import it.unimi.dsi.fastutil.longs.Long2BooleanMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectMaps;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheck;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;
import java.util.Iterator;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.LongPredicate;

@Mixin(StructureCheck.class)
public class MixinStructureChecker {

    @Mutable
    @Shadow @Final private Long2ObjectMap<Object2IntMap<Structure>> loadedChunks;

    @Mutable
    @Shadow @Final private Map<Structure, Long2BooleanMap> featureChecks;

    @Unique
    private Object mapMutex = new Object();

    @Inject(method = "<init>", at = @At(value = "RETURN"))
    private void onInit(CallbackInfo info) {
        this.mapMutex = new Object();
        this.loadedChunks = Long2ObjectMaps.synchronize(this.loadedChunks);
        this.featureChecks = Object2ObjectMaps.synchronize(new Object2ObjectOpenHashMap<>(), this.mapMutex);
    }

    @Group(name = "fastchunkgen$featureCheckLock", min = 1, max = 1)
    @Redirect(method = "checkStart", require = 0, at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/longs/Long2BooleanMap;computeIfAbsent(JLit/unimi/dsi/fastutil/longs/Long2BooleanFunction;)Z", remap = false))
    private boolean fastchunkgen$lockedFeatureCheck(Long2BooleanMap checks, long chunkKey, Long2BooleanFunction canCreate) {
        return fastchunkgen$featureCheck(checks, chunkKey, canCreate::get);
    }

    @Group(name = "fastchunkgen$featureCheckLock", min = 1, max = 1)
    @Redirect(method = "checkStart", require = 0, at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/longs/Long2BooleanMap;computeIfAbsent(JLjava/util/function/LongPredicate;)Z", remap = false))
    private boolean fastchunkgen$lockedFeatureCheckPredicate(Long2BooleanMap checks, long chunkKey, LongPredicate canCreate) {
        return fastchunkgen$featureCheck(checks, chunkKey, canCreate);
    }

    @Unique
    private boolean fastchunkgen$featureCheck(Long2BooleanMap checks, long chunkKey, LongPredicate canCreate) {
        //noinspection SynchronizeOnNonFinalField
        synchronized (this.mapMutex) {
            if (checks.containsKey(chunkKey)) return checks.get(chunkKey);
        }
        final boolean result = canCreate.test(chunkKey);
        //noinspection SynchronizeOnNonFinalField
        synchronized (this.mapMutex) {
            if (!this.loadedChunks.containsKey(chunkKey)) checks.put(chunkKey, result);
        }
        return result;
    }

    @Redirect(method = "storeFullResults", at = @At(value = "INVOKE", target = "Ljava/util/Collection;forEach(Ljava/util/function/Consumer;)V"))
    private void redirectForEach(Collection<Long2BooleanMap> instance, Consumer<Long2BooleanMap> consumer) {
        //noinspection SynchronizeOnNonFinalField
        synchronized (this.mapMutex) {
            final Iterator<Long2BooleanMap> iterator = instance.iterator();
            while (iterator.hasNext()) {
                final Long2BooleanMap next = iterator.next();
                consumer.accept(next);
                if (next.isEmpty()) iterator.remove();
            }
        }
    }

}

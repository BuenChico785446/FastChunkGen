package com.misanthropy.fastchunkgen.fixes.general.threading_issues.mixin;

import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.function.LongPredicate;

@Mixin(PersistentEntitySectionManager.class)
public class MixinPersistentEntitySectionManager {

    @Group(name = "fastchunkgen$processUnloadsSnapshot", min = 1, max = 1)
    @Redirect(method = "processUnloads", require = 0, at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/longs/LongSet;removeIf(Ljava/util/function/LongPredicate;)Z", remap = false))
    private boolean fastchunkgen$removeIfOnSnapshot(LongSet chunksToUnload, LongPredicate shouldRemove) {
        return fastchunkgen$removeOnSnapshot(chunksToUnload, shouldRemove);
    }

    @Group(name = "fastchunkgen$processUnloadsSnapshot", min = 1, max = 1)
    @Redirect(method = "processUnloads", require = 0, at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/longs/LongSet;removeIf(Lit/unimi/dsi/fastutil/longs/LongPredicate;)Z", remap = false))
    private boolean fastchunkgen$removeIfOnSnapshotFastutil(LongSet chunksToUnload, it.unimi.dsi.fastutil.longs.LongPredicate shouldRemove) {
        return fastchunkgen$removeOnSnapshot(chunksToUnload, shouldRemove);
    }

    private static boolean fastchunkgen$removeOnSnapshot(LongSet chunksToUnload, LongPredicate shouldRemove) {
        if (chunksToUnload.isEmpty()) return false;
        boolean removed = false;
        for (long pos : chunksToUnload.toLongArray()) {
            if (chunksToUnload.contains(pos) && shouldRemove.test(pos)) {
                chunksToUnload.remove(pos);
                removed = true;
            }
        }
        return removed;
    }

}

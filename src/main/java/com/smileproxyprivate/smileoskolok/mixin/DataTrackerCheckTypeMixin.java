package com.smileproxyprivate.smileoskolok.mixin;

import com.smileproxyprivate.smileoskolok.SmileOskolok;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.concurrent.atomic.AtomicBoolean;

@Mixin(DataTracker.class)
public class DataTrackerCheckTypeMixin {

    private static final AtomicBoolean SMILEOSKOLOK$BYPASS_REPORTED = new AtomicBoolean();

    /**
     * Пропускает checkType, чтобы клиент не падал с IllegalStateException на
     * серверных данных с нестандартными типами. Пропуск больше не проходит
     * молча: первый случай логируется вместе со стеком вызовов.
     */
    @Redirect(
        method = "set(Lnet/minecraft/entity/data/TrackedData;Ljava/lang/Object;Z)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/data/DataTracker;checkType(Lnet/minecraft/entity/data/TrackedData;Ljava/lang/Object;)V"
        )
    )
    private void redirectCheckType(TrackedData<?> key, Object value) {
        if (SMILEOSKOLOK$BYPASS_REPORTED.compareAndSet(false, true)) {
            SmileOskolok.LOGGER.warn(
                "DataTracker type check is bypassed by SmileOskolok (id={}, value={}); "
                    + "this is logged once per session",
                key == null ? "unknown" : key.id(),
                value,
                new IllegalStateException("DataTracker#checkType bypass call site")
            );
        }
    }
}

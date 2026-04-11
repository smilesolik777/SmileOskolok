package com.smileproxyprivate.smileoskolok.mixin;

import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(DataTracker.class)
public class DataTrackerCheckTypeMixin {
    
    @Redirect(
        method = "set(Lnet/minecraft/entity/data/TrackedData;Ljava/lang/Object;Z)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/entity/data/DataTracker;checkType(Lnet/minecraft/entity/data/TrackedData;Ljava/lang/Object;)V"
        )
    )
    private void redirectCheckType(TrackedData<?> key, Object value) {
        // Полностью пропускаем вызов checkType
        // Это предотвратит выброс IllegalStateException
    }
}

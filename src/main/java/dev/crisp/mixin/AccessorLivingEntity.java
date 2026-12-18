package dev.crisp.mixin;

import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes the protected handSwingTicks field so HandSwing module can read/modify it
 * without illegal reflective access. This is the correct Mixin pattern for this.
 */
@Mixin(LivingEntity.class)
public interface AccessorLivingEntity {
    @Accessor("handSwingTicks")
    int getHandSwingTicks();

    @Accessor("handSwingTicks")
    void setHandSwingTicks(int ticks);
}

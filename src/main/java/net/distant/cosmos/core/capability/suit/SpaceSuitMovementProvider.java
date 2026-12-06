package net.distant.cosmos.core.capability.suit;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class SpaceSuitMovementProvider implements ICapabilitySerializable<CompoundTag> {
    public static final Capability<SpaceSuitMovementCapability> CAPABILITY =
            CapabilityManager.get(new CapabilityToken<>() {});
    private final LazyOptional<SpaceSuitMovementCapability> lazyCapability =
            LazyOptional.of(SpaceSuitMovementCapability::new);
    @Nonnull
    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> requestedCapability, @Nullable Direction side){
        return requestedCapability == CAPABILITY ? lazyCapability.cast() : LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        return lazyCapability.map(SpaceSuitMovementCapability::serializeNBT).orElseGet(CompoundTag::new);
    }

    @Override
    public void deserializeNBT(CompoundTag serializedSuitMovementTag) {
        lazyCapability.ifPresent(suitMovement -> suitMovement.deserializeNBT(serializedSuitMovementTag));
    }
}

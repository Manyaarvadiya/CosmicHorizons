package net.distant.cosmos.core.capability.ship;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.concurrent.atomic.AtomicReference;

public class PlayerRotationsProvider implements ICapabilitySerializable<CompoundTag> {
    public static final Capability<PlayerRotations> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {
    });
    private final LazyOptional<PlayerRotations> playerRotationsLazyOptional;

    private static boolean shouldReturnCap = false;

    public PlayerRotationsProvider() {
        this.playerRotationsLazyOptional = LazyOptional.of(() -> new PlayerRotations());
    }

    @Nonnull
    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> requestedCapability, @Nullable Direction side) {
        if (requestedCapability == CAPABILITY && shouldReturnCap) {
            return playerRotationsLazyOptional.cast();
        }
        return LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        AtomicReference<CompoundTag> rotationsTagRef = new AtomicReference<>(new CompoundTag());
        playerRotationsLazyOptional.ifPresent(rotations->rotationsTagRef.set(rotations.serializeNBT()));
        return rotationsTagRef.get();
    }

    @Override
    public void deserializeNBT(CompoundTag serializedRotationsTag) {
        playerRotationsLazyOptional.ifPresent(rotations->rotations.deserializeNBT(serializedRotationsTag));
    }
}

package net.distant.cosmos.core.capability.ship;

import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.util.INBTSerializable;
import org.joml.Quaternionf;


public class PlayerRotations implements INBTSerializable<CompoundTag> {
    private Quaternionf rotations = new Quaternionf();
    private Quaternionf rotationsO = new Quaternionf();

    public Quaternionf getRotationsO() {
        return rotationsO;
    }

    public Quaternionf getRotations(){
        return rotations;
    }
    public Quaternionf getRotations(float partialTicks){
        Quaternionf rotations = getRotationsO().slerp(getRotations(), partialTicks, new Quaternionf());
        return rotations;
    }

    public void setRotations(Quaternionf rotations) {
        setRotationsO(this.rotations);
        this.rotations=rotations;
    }

    public void setRotationsO(Quaternionf rotationsO){
        this.rotationsO=rotationsO;
    }

    @Override
    public CompoundTag serializeNBT(){
        CompoundTag rotationsSaveTag = new CompoundTag();
        rotationsSaveTag.putFloat("x",rotations.x);
        rotationsSaveTag.putFloat("y",rotations.y);
        rotationsSaveTag.putFloat("z",rotations.z);
        rotationsSaveTag.putFloat("w",rotations.w);
        rotationsSaveTag.putFloat("xO",rotationsO.x);
        rotationsSaveTag.putFloat("yO",rotationsO.y);
        rotationsSaveTag.putFloat("zO",rotationsO.z);
        rotationsSaveTag.putFloat("wO",rotationsO.w);
        return rotationsSaveTag;
    }

    @Override
    public void deserializeNBT(CompoundTag rotationsSaveTag) {
        rotations.x = rotationsSaveTag.getFloat("x");
        rotations.y = rotationsSaveTag.getFloat("y");
        rotations.z = rotationsSaveTag.getFloat("z");
        rotations.w=rotationsSaveTag.getFloat("w");
        rotationsO.x = rotationsSaveTag.getFloat("xO");
        rotationsO.y = rotationsSaveTag.getFloat("yO");
        rotationsO.z = rotationsSaveTag.getFloat("zO");
        rotationsO.w = rotationsSaveTag.getFloat("wO");
    }

}

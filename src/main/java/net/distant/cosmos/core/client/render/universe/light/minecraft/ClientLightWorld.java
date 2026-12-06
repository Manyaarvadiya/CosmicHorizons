package net.distant.cosmos.core.client.render.universe.light.minecraft;

import net.distant.cosmos.api.universe.light.LightWorld;
import net.distant.cosmos.api.universe.light.SectionOpacity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class ClientLightWorld implements LightWorld {

    private final Minecraft minecraft;
    private final ClientLevel clientLevel;
    // one shared view object, section() just rebinds it. dont keep the result around bcs the next call overwrites it
    private final ClientSectionOpacity reusableSectionOpacity = new ClientSectionOpacity();

    public ClientLightWorld(Minecraft minecraft, ClientLevel clientLevel){
        this.minecraft = minecraft;
        this.clientLevel = clientLevel;
    }

    @Override
    public int minSection(){
        return clientLevel.getMinSection();
    }

    @Override
    public int sectionCount() {
        return clientLevel.getSectionsCount();
    }

    // false = dont load it, just ask if its there
    @Override
    public boolean isChunkLoaded(int chunkX,int chunkZ){
        return clientLevel.getChunkSource().getChunk(chunkX, chunkZ,ChunkStatus.FULL, false) != null;
    }

    @Override
    public SectionOpacity section(int chunkX, int sectionY, int chunkZ) {
        LevelChunk loadedChunk = clientLevel.getChunkSource().getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
        if (loadedChunk == null) return null;
        int sectionIndexInChunk = sectionY - clientLevel.getMinSection();
        if(sectionIndexInChunk < 0 || sectionIndexInChunk >= loadedChunk.getSectionsCount()) return null;
        return reusableSectionOpacity.bind(loadedChunk.getSection(sectionIndexInChunk));
    }
    @Override
    public void requestRemesh(int sectionX, int sectionY, int sectionZ) {
        minecraft.levelRenderer.setSectionDirty(sectionX,sectionY,sectionZ);
    }
}

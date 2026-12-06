package net.distant.cosmos.api.universe.loader;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.distant.cosmos.CosmosMod;
import net.distant.cosmos.api.universe.Cosmos;
import net.distant.cosmos.api.universe.convert.BodyIO;
import net.distant.cosmos.api.universe.convert.StarScapeIO;
import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.StarScape;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.*;

// loads / reads the jsons from network
// it worked with the editor but now that will be a seperate mod
public final class UniverseLoader {

    private static final Gson GSON = new GsonBuilder().create();
    private static final String NAMESPACE = "cosmos";
    private static final String ROOT = "universe";

    private UniverseLoader() {}

    public static LoadResult prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
        Map<ResourceLocation, JsonObject> raw = new LinkedHashMap<>();
        for(Map.Entry<ResourceLocation, Resource> entry :
                resourceManager.listResources(ROOT, file -> file.getPath().endsWith(".json")).entrySet()) {
            ResourceLocation location = entry.getKey();
            if(!location.getNamespace().equals(NAMESPACE)) continue;
            try (Reader reader = new InputStreamReader(entry.getValue().open(), StandardCharsets.UTF_8)) {
                raw.put(location, GSON.fromJson(reader, JsonObject.class));
            } catch(Exception readFailure) {
                CosmosMod.LOGGER.error("[CosmosMod] Failed to read " + location + ": " + readFailure.getMessage());
            }
        }

        return buildFolders(raw);
    }

    private static LoadResult buildFolders(Map<ResourceLocation, JsonObject> raw){
        Map<String, JsonObject> starscapeFiles = new LinkedHashMap<>();
        Map<String, List<Map.Entry<String, JsonObject>>> bodyFilesByFolder = new LinkedHashMap<>();

        for (Map.Entry<ResourceLocation, JsonObject> entry : raw.entrySet()) {
            String path = entry.getKey().getPath().substring((ROOT + "/").length());
            String folder = topFolder(path);

            if (path.indexOf('/') == path.lastIndexOf('/')) {
                starscapeFiles.put(folder, entry.getValue());
            }else {
                String bodyPath = path.replaceAll("\\.json$", "");
                bodyFilesByFolder.computeIfAbsent(folder, folderName -> new ArrayList<>())
                        .add(Map.entry(bodyPath, entry.getValue()));
            }
        }
        CosmosMod.LOGGER.info("[CosmosMod] Prepared: " + starscapeFiles.size() + " starscape(s), "
                + raw.size() + " total json file(s).");
        return new LoadResult(starscapeFiles, bodyFilesByFolder);
    }

    private static String topFolder(String path) {
        int slash = path.indexOf('/');
        return slash == -1 ? path : path.substring(0, slash);
    }

    public static LoadReport apply(LoadResult loadResult) {
        List<StarScape> loaded=new ArrayList<>();
        List<LoadReport.Failure> failures = new ArrayList<>();
        int bodies = 0;

        for (Map.Entry<String, JsonObject> entry : loadResult.starscapeFiles.entrySet()){
            String folderKey = entry.getKey();
            String file = ROOT + "/" + folderKey + ".json";
            try {
                // do a new read
                StarScape starScape = StarScapeIO.read(entry.getValue());
                starScape.folderKey = folderKey;

                List<Body> members = new ArrayList<>();
                for(Map.Entry<String, JsonObject> bodyFile :
                        loadResult.bodyFilesByFolder.getOrDefault(folderKey, List.of())) {
                    file = ROOT + "/" + bodyFile.getKey() + ".json";
                    members.add(BodyIO.read(bodyFile.getKey(), bodyFile.getValue()));
                }
                starScape.putAll(members);

                loaded.add(starScape);
                bodies += members.size();
            } catch (Exception loadFailure){
                failures.add(new LoadReport.Failure(file, String.valueOf(loadFailure.getMessage())));
                CosmosMod.LOGGER.error("[CosmosMod] Failed to load the starscape '" + folderKey + "' at " + file + ": " + loadFailure);
            }
        }

        Cosmos.replaceAll(loaded);
        CosmosMod.LOGGER.info("[CosmosMod] Universe ready - " + loaded.size() + " starscape(s), " + bodies + " bodie(s), " + failures.size() + " broken.");
        return new LoadReport(loaded.size(), bodies, failures);
    }

    public static class LoadResult {
        final Map<String, JsonObject> starscapeFiles;
        final Map<String, List<Map.Entry<String, JsonObject>>> bodyFilesByFolder;
        LoadResult(Map<String, JsonObject> starscapeFiles,
                   Map<String, List<Map.Entry<String, JsonObject>>> bodyFilesByFolder) {
            this.starscapeFiles = starscapeFiles;
            this.bodyFilesByFolder = bodyFilesByFolder;
        }
    }
}
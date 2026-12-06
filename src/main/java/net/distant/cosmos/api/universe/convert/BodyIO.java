package net.distant.cosmos.api.universe.convert;

import com.google.gson.JsonObject;
import net.distant.cosmos.api.universe.data.Body;
import net.distant.cosmos.api.universe.data.Defaults;
import net.distant.cosmos.api.universe.data.object.BlackHole;
import net.distant.cosmos.api.universe.data.object.Planet;
import net.distant.cosmos.api.universe.data.object.Star;

public final class BodyIO {

    private BodyIO(){}

    public static Body read(String path, JsonObject json) {
        String type = json.get("type").getAsString();
        Body body = switch (type) {
            case "TEMP", "PRE","WARP" -> readStellar(json, type);
            default -> readPlanet(json, type);
        };

        body.path = path;
        body.name = json.has("name") ? json.get("name").getAsString() : path;
        body.parent=json.has("parent") ? json.get("parent").getAsString() : null;
        body.model = ModelIO.read(json.getAsJsonObject("model"));
        body.info = InfoIO.read(json.getAsJsonObject("info"));

        if(json.has("dimension")){
            JsonObject dim = json.getAsJsonObject("dimension");
            body.dimensionId = dim.has("id") ? dim.get("id").getAsString() : null;
            body.dimensionGravity = dim.has("gravity") ? dim.get("gravity").getAsFloat() : Defaults.DIMENSION_GRAVITY;
            body.dimensionEscapeRadius = dim.has("horizon") ? dim.get("horizon").getAsFloat() : Defaults.DIMENSION_ESCAPE_RADIUS;
        }

        if(json.has("sky")) {
            body.sky = SkyIO.read(json.getAsJsonObject("sky"));
            body.sky.weather = WeatherIO.read(json.getAsJsonObject("weather"));
        }

        return body;
    }

    private static Body readStellar(JsonObject json, String type) {
        if (type.equals("WARP")) {
            BlackHole blackHole = new BlackHole();
            blackHole.warp();
            return blackHole;
        }

        boolean isBlackHole = json.has("accretion");

        if(isBlackHole){
            BlackHole blackHole = new BlackHole();
            blackHole.colorMode = BlackHole.ColorMode.valueOf(type);
            blackHole.temperatureK = json.has("temperature") ? json.get("temperature").getAsFloat() : Defaults.STAR_TEMPERATURE_K;

            JsonObject accretion = json.getAsJsonObject("accretion");
            blackHole.accretionSpeed =accretion.has("speed") ? accretion.get("speed").getAsFloat() : Defaults.BLACKHOLE_ACCRETION_SPEED;
            blackHole.accretionScale = accretion.has("scale") ? accretion.get("scale").getAsFloat() : Defaults.BLACKHOLE_ACCRETION_SCALE;
            blackHole.accretionTwist= accretion.has("twist") ? accretion.get("twist").getAsFloat() : Defaults.BLACKHOLE_ACCRETION_TWIST;

            if(json.has("colors")) {
                JsonObject colorsJson = json.getAsJsonObject("colors");
                blackHole.accretionInnerColor= Vec.v3(colorsJson, "inner", Defaults.BLACKHOLE_INNER_COLOR);
                blackHole.accretionMiddleColor = Vec.v3(colorsJson, "middle", Defaults.BLACKHOLE_MIDDLE_COLOR);
                blackHole.accretionOuterColor = Vec.v3(colorsJson, "outer", Defaults.BLACKHOLE_OUTER_COLOR);
                blackHole.bloomColor = Vec.v3(colorsJson, "bloom", Defaults.BLACKHOLE_BLOOM_COLOR);
            }
            return blackHole;
        }

        float temperature = json.has("temperature") ? json.get("temperature").getAsFloat() : Defaults.STAR_TEMPERATURE_K;
        Star star = new Star();
        star.colorMode = Star.ColorMode.valueOf(type);
        star.temperatureK = temperature;
        star.luminosity = json.has("luminosity") ? json.get("luminosity").getAsFloat() : Defaults.STAR_LUMINOSITY;
        if(json.has("colors")){
            JsonObject colorsJson = json.getAsJsonObject("colors");
            star.rim = Vec.v3(colorsJson, "rim", Defaults.STAR_SUN_COLOR);
            star.core = Vec.v3(colorsJson, "core", Defaults.STAR_INNER_COLOR);
            star.bloom = Vec.v3(colorsJson, "bloom", Defaults.STAR_BLOOM_COLOR);
        }
        return star;
    }

    private static Planet readPlanet(JsonObject json,String type) {
        Planet planet = new Planet();
        planet.planetType = Planet.Type.valueOf(type);
        planet.textures = TextureIO.read(json.getAsJsonObject("textures"), json.getAsJsonObject("emission"));
        planet.atmosphere = AtmosphereIO.read(json.getAsJsonObject("atmosphere"));
        planet.clouds = CloudsIO.read(json.getAsJsonObject("cloud"));
        planet.rings.addAll(RingIO.readAll(json));
        return planet;
    }

    public static JsonObject write(Body body) {
        JsonObject json = new JsonObject();
        json.addProperty("name", body.name);
        json.addProperty("type", typeString(body));
        if (body.hasParent()) json.addProperty("parent", body.parent);

        json.add("model", ModelIO.write(body.model));
        if (!body.info.isEmpty()) json.add("info", InfoIO.write(body.info));

        if (body.dimensionId != null){
            JsonObject dim = new JsonObject();
            dim.addProperty("id", body.dimensionId);
            dim.addProperty("gravity", body.dimensionGravity);
            dim.addProperty("horizon", body.dimensionEscapeRadius);
            json.add("dimension", dim);
        }

        if (body.hasSky()){
            json.add("sky", SkyIO.write(body.sky));
            if (body.sky.hasWeather()) json.add("weather", WeatherIO.write(body.sky.weather));
        }

        switch (body.kind){
            case STAR -> writeStar(json, (Star) body);
            case BLACKHOLE -> writeBlackHole(json, (BlackHole) body);
            case PLANET -> writePlanet(json, (Planet) body);
        }

        return json;
    }

    private static String typeString(Body body) {
        return switch (body.kind) {
            case STAR -> ((Star) body).colorMode.name();
            case BLACKHOLE -> ((BlackHole) body).colorMode.name();
            case PLANET -> ((Planet) body).planetType.name();
        };
    }

    private static void writeStar(JsonObject json, Star star){
        json.addProperty("temperature", star.temperatureK);
        json.addProperty("luminosity", star.luminosity);
        if (star.colorMode == Star.ColorMode.PRE) {
            JsonObject colorsJson = new JsonObject();
            // inner is changed to rim color, it made more sense
            colorsJson.add("rim", Vec.arr(star.rim));
            colorsJson.add("core", Vec.arr(star.core));
            colorsJson.add("bloom", Vec.arr(star.bloom));
            json.add("colors", colorsJson);
        }
    }
    private static void writeBlackHole(JsonObject json, BlackHole blackHole){
        if (blackHole.colorMode == BlackHole.ColorMode.WARP) return;

        json.addProperty("temperature", blackHole.temperatureK);
        JsonObject accretion=new JsonObject();
        accretion.addProperty("speed", blackHole.accretionSpeed);
        accretion.addProperty("scale", blackHole.accretionScale);
        accretion.addProperty("twist", blackHole.accretionTwist);
        json.add("accretion", accretion);
        if (blackHole.colorMode == BlackHole.ColorMode.PRE){
            JsonObject colorsJson = new JsonObject();
            // the color is called inner now instead of sun
            colorsJson.add("inner", Vec.arr(blackHole.accretionInnerColor));
            colorsJson.add("middle", Vec.arr(blackHole.accretionMiddleColor));
            colorsJson.add("outer", Vec.arr(blackHole.accretionOuterColor));
            colorsJson.add("bloom", Vec.arr(blackHole.bloomColor));
            json.add("colors", colorsJson);
        }
    }

    private static void writePlanet(JsonObject json, Planet planet) {
        json.add("textures", TextureIO.writeTextures(planet.textures));
        json.add("emission", TextureIO.writeEmission(planet.textures));

        if(planet.hasAtmosphere()) json.add("atmosphere", AtmosphereIO.write(planet.atmosphere));
        if (planet.hasClouds()) json.add("cloud", CloudsIO.write(planet.clouds));
        if (planet.hasRings()) json.add("rings", RingIO.writeAll(planet.rings));
    }
}
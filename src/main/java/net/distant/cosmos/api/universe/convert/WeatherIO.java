package net.distant.cosmos.api.universe.convert;

import com.google.gson.JsonObject;
import net.distant.cosmos.api.universe.data.weather.Aurora;
import net.distant.cosmos.api.universe.data.weather.Meteor;
import net.distant.cosmos.api.universe.data.weather.Storm;
import net.distant.cosmos.api.universe.data.weather.Weather;

public final class WeatherIO {

    private WeatherIO() {}

    public static Weather read(JsonObject json) {
        Weather weather = new Weather();
        if (json == null) return weather;

        if (json.has("aurora")) {
            JsonObject auroraJson = json.getAsJsonObject("aurora");
            Aurora aurora = new Aurora();
            aurora.top = Vec.v3(auroraJson, "top", aurora.top);
            aurora.upper = Vec.v3(auroraJson,"upper", aurora.upper);
            aurora.mid= Vec.v3(auroraJson, "mid", aurora.mid);
            aurora.bottom = Vec.v3(auroraJson, "bottom", aurora.bottom);
            aurora.gradient = auroraJson.has("gradient") ? auroraJson.get("gradient").getAsFloat() : aurora.gradient;
            if (auroraJson.has("biomes")){
                for (var biomeJson : auroraJson.getAsJsonArray("biomes")) aurora.biomes.add(biomeJson.getAsString());
            }
            weather.aurora = aurora;
        }

        if (json.has("meteor")) {
            JsonObject meteorJson = json.getAsJsonObject("meteor");
            Meteor meteor = new Meteor();
            meteor.shower = meteorJson.has("shower") ? meteorJson.get("shower").getAsFloat() : meteor.shower;
            meteor.crash = meteorJson.has("crash") ? meteorJson.get("crash").getAsFloat() : meteor.crash;
            meteor.timer = meteorJson.has("timer") ? meteorJson.get("timer").getAsInt() : meteor.timer;
            meteor.bunches = meteorJson.has("bunches") ? meteorJson.get("bunches").getAsInt() : meteor.bunches;
            meteor.bunchSize =meteorJson.has("bunchSize") ? meteorJson.get("bunchSize").getAsInt() : meteor.bunchSize;
            meteor.randoms=meteorJson.has("randoms") ? meteorJson.get("randoms").getAsInt() : meteor.randoms;
            meteor.atmosphere = meteorJson.has("atmosphere") && meteorJson.get("atmosphere").getAsBoolean();
            weather.meteor = meteor;
        }

        if (json.has("storm")) {
            JsonObject stormJson = json.getAsJsonObject("storm");
            Storm storm = new Storm();
            storm.twister = stormJson.has("twister") ? stormJson.get("twister").getAsFloat() : storm.twister;
            storm.tornado = stormJson.has("tornado") ? stormJson.get("tornado").getAsFloat() : storm.tornado;
            storm.thunder = stormJson.has("thunder") ? stormJson.get("thunder").getAsFloat() : storm.thunder;
            storm.color=Vec.v3(stormJson, "color", storm.color);
            storm.timer = stormJson.has("timer") ? stormJson.get("timer").getAsInt() : storm.timer;
            weather.storm = storm;
        }

        return weather;
    }

    public static JsonObject write(Weather weather) {
        JsonObject json = new JsonObject();

        if (weather.aurora != null) {
            Aurora aurora = weather.aurora;
            JsonObject auroraJson = new JsonObject();
            auroraJson.add("top", Vec.arr(aurora.top));
            auroraJson.add("upper", Vec.arr(aurora.upper));
            auroraJson.add("mid", Vec.arr(aurora.mid));
            auroraJson.add("bottom", Vec.arr(aurora.bottom));
            auroraJson.addProperty("gradient", aurora.gradient);
            var biomes = new com.google.gson.JsonArray();
            aurora.biomes.forEach(biomes::add);
            auroraJson.add("biomes", biomes);
            json.add("aurora", auroraJson);
        }

        if (weather.meteor != null) {
            Meteor meteor = weather.meteor;
            JsonObject meteorJson =new JsonObject();
            meteorJson.addProperty("shower", meteor.shower);
            meteorJson.addProperty("crash", meteor.crash);
            meteorJson.addProperty("timer", meteor.timer);
            meteorJson.addProperty("bunches",meteor.bunches);
            meteorJson.addProperty("bunchSize", meteor.bunchSize);
            meteorJson.addProperty("randoms", meteor.randoms);
            meteorJson.addProperty("atmosphere",meteor.atmosphere);
            json.add("meteor", meteorJson);
        }

        if (weather.storm != null) {
            Storm storm = weather.storm;
            JsonObject stormJson = new JsonObject();
            stormJson.addProperty("twister", storm.twister);
            stormJson.addProperty("tornado", storm.tornado);
            stormJson.addProperty("thunder", storm.thunder);
            stormJson.add("color", Vec.arr(storm.color));
            stormJson.addProperty("timer", storm.timer);
            json.add("storm", stormJson);
        }

        return json;
    }
}

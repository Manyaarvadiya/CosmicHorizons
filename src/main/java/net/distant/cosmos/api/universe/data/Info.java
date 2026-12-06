package net.distant.cosmos.api.universe.data;
import java.util.LinkedHashMap;
import java.util.Map;

// higher documentation will be covered later when fix - making the editor
// this is for later when the telescope and custom screen to nodules are added
public class Info {

    private final Map<String, String> fields = new LinkedHashMap<>();

    public Info set(String settingName, String settingValue){
        fields.put(settingName, settingValue);
        return this;
    }

    public Info set(String settingName, Number settingValue) {
        fields.put(settingName, String.valueOf(settingValue));
        return this;
    }

    public String get(String key) {
        return fields.get(key);
    }

    public String get(String key, String fallback) {
        return fields.getOrDefault(key, fallback);
    }

    public float getFloat(String key, float fallback) {
        String raw = fields.get(key);
        if (raw == null) return fallback;
        try {
            return Float.parseFloat(raw);
        } catch(NumberFormatException notANumber) {
            return fallback;
        }
    }

    public boolean has(String key) {
        return fields.containsKey(key);
    }

    public Map<String, String> fields() {
        return fields;
    }

    public String classification() {
        return get("classification");
    }

    public String bodyType() {
        return get("type");
    }

    public String composition() {
        return get("composition");
    }

    public float life(){
        return getFloat("life", 0f);
    }

    public float temperature() {
        return getFloat("temperature", 0f);
    }

    public boolean isEmpty() {
        return fields.isEmpty();
    }
}

package com.itismob.s02.salazar.allenaedelweiss.myapplication.data;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import java.lang.reflect.Type;
import java.util.List;

public class WorkDetailResponse {
    public String title;
    public DescriptionWrapper description;
    public List<String> subjects;
    public List<Integer> covers;

    public static class DescriptionWrapper {
        public final String text;

        public DescriptionWrapper(String text) {
            this.text = text;
        }
    }

    // Safely handles Open Library returning "description" as either a String or {"value": "..."}
    public static class DescriptionDeserializer implements JsonDeserializer<DescriptionWrapper> {
        @Override
        public DescriptionWrapper deserialize(
                JsonElement json,
                Type typeOfT,
                JsonDeserializationContext context
        ) throws JsonParseException {
            if (json.isJsonPrimitive()) {
                return new DescriptionWrapper(json.getAsString());
            } else if (json.isJsonObject() && json.getAsJsonObject().has("value")) {
                return new DescriptionWrapper(json.getAsJsonObject().get("value").getAsString());
            }
            return new DescriptionWrapper("No synopsis available.");
        }
    }
}
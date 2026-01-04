package com.linkedup.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

import java.util.Optional;

public final class ComponentJsonUtil {

    private ComponentJsonUtil() {
    }

    public static String toJson(Component component) {
        if (component == null) return "\"\"";
        Optional<JsonElement> encoded = ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE, component).result();
        return encoded.map(JsonElement::toString).orElse("\"\"");
    }

    public static Component fromJson(String json) {
        if (json == null || json.isBlank()) return Component.empty();
        JsonElement element;
        try {
            element = JsonParser.parseString(json);
        } catch (Exception e) {
            return Component.literal(json);
        }
        return ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, element).result().orElse(Component.literal(json));
    }
}


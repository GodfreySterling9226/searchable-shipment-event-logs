package learning.logistics;

import java.util.Collection;
import java.util.Map;

final class Json {
    private Json() {}

    static String encode(Object value) {
        if (value == null) return "null";
        if (value instanceof String text) return quote(text);
        if (value instanceof Number || value instanceof Boolean) return value.toString();
        if (value instanceof Map<?, ?> map) {
            return map.entrySet().stream()
                    .map(e -> quote(e.getKey().toString()) + ":" + encode(e.getValue()))
                    .reduce("{", (left, item) -> left.equals("{") ? left + item : left + "," + item) + "}";
        }
        if (value instanceof Collection<?> values) {
            return values.stream().map(Json::encode)
                    .reduce("[", (left, item) -> left.equals("[") ? left + item : left + "," + item) + "]";
        }
        throw new IllegalArgumentException("Unsupported JSON value: " + value.getClass().getName());
    }

    static boolean booleanField(String json, String name) {
        return json.matches("(?s).*\\\"" + name + "\\\"\\s*:\\s*true.*");
    }

    static String stringField(String json, String name, String fallback) {
        var matcher = java.util.regex.Pattern.compile("\\\"" + name + "\\\"\\s*:\\s*\\\"((?:\\\\.|[^\\\"])*)\\\"")
                .matcher(json);
        return matcher.find() ? matcher.group(1).replace("\\\"", "\"").replace("\\\\", "\\") : fallback;
    }

    private static String quote(String text) {
        return "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t") + "\"";
    }
}

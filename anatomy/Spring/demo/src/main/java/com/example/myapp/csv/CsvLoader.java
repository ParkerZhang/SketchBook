package com.example.myapp.csv;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CsvLoader {

    public static <T> List<T> load(Class<T> type, String resourcePath) {
        return load(type, readLines(resourcePath));
    }

    public static <T> List<T> load(Class<T> type, List<String> lines) {
        if (lines.isEmpty()) {
            return List.of();
        }
        var headers = parseLine(lines.get(0));

        if (type.isInterface()) {
            return loadFromInterface(type, headers, lines);
        }
        return loadFromConcreteClass(type, headers, lines);
    }

    // ---- Interface (dynamic proxy) path ----

    @SuppressWarnings("unchecked")
    private static <T> List<T> loadFromInterface(Class<T> type, List<String> headers, List<String> lines) {
        var result = new ArrayList<T>();
        for (int i = 1; i < lines.size(); i++) {
            var values = parseLine(lines.get(i));
            var row = buildRowMap(headers, values);
            var proxy = (T) Proxy.newProxyInstance(
                type.getClassLoader(),
                new Class<?>[]{type},
                new CsvInvocationHandler(row));
            result.add(proxy);
        }
        return result;
    }

    private static Map<String, String> buildRowMap(List<String> headers, List<String> values) {
        var map = new HashMap<String, String>();
        for (int i = 0; i < headers.size() && i < values.size(); i++) {
            map.put(headers.get(i), values.get(i));
        }
        return map;
    }

    private record CsvInvocationHandler(Map<String, String> row) implements InvocationHandler {

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            var propertyName = resolvePropertyName(method);
            if (propertyName == null) {
                return delegateObjectMethod(method, args);
            }
            var raw = lookupValue(propertyName);
            if (raw == null) return defaultForType(method.getReturnType());
            return convert(raw, method.getReturnType());
        }

        private String resolvePropertyName(Method method) {
            var name = method.getName();
            if (name.startsWith("get") && name.length() > 3 && Character.isUpperCase(name.charAt(3))) {
                return Character.toLowerCase(name.charAt(3)) + name.substring(4);
            }
            if (name.startsWith("is") && name.length() > 2 && Character.isUpperCase(name.charAt(2))) {
                return Character.toLowerCase(name.charAt(2)) + name.substring(3);
            }
            return null;
        }

        private String lookupValue(String propertyName) {
            for (var entry : row.entrySet()) {
                if (entry.getKey().equalsIgnoreCase(propertyName)) {
                    return entry.getValue();
                }
            }
            return null;
        }

        private Object delegateObjectMethod(Method method, Object[] args) {
            try {
                return switch (method.getName()) {
                    case "toString" -> row.toString();
                    case "hashCode" -> row.hashCode();
                    case "equals" -> args != null && args.length > 0
                        && proxyEquals(args[0]);
                    default -> throw new UnsupportedOperationException(method.getName());
                };
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        private boolean proxyEquals(Object other) {
            if (other == null) return false;
            if (!Proxy.isProxyClass(other.getClass())) return false;
            var h = Proxy.getInvocationHandler(other);
            return h instanceof CsvInvocationHandler otherHandler
                && row.equals(otherHandler.row);
        }

        private Object defaultForType(Class<?> type) {
            if (!type.isPrimitive()) return null;
            if (type == int.class) return 0;
            if (type == long.class) return 0L;
            if (type == double.class) return 0.0;
            if (type == boolean.class) return false;
            return null;
        }
    }

    // ---- Concrete class path ----

    private static <T> List<T> loadFromConcreteClass(Class<T> type, List<String> headers, List<String> lines) {
        var columnMapping = buildColumnMapping(type, headers);

        var result = new ArrayList<T>();
        for (int i = 1; i < lines.size(); i++) {
            var values = parseLine(lines.get(i));
            result.add(createInstance(type, columnMapping, values));
        }
        return result;
    }

    private static List<ColumnMapping> buildColumnMapping(Class<?> type, List<String> headers) {
        var mappings = new ArrayList<ColumnMapping>();
        Class<?> current = type;
        while (current != null && current != Object.class) {
            for (var field : current.getDeclaredFields()) {
                if (mappings.stream().anyMatch(m -> m.field.getName().equals(field.getName()))) {
                    continue;
                }
                var columnName = resolveColumnName(field);
                var headerIndex = findHeaderIndex(headers, columnName);
                if (headerIndex >= 0) {
                    mappings.add(new ColumnMapping(field, headerIndex));
                }
            }
            current = current.getSuperclass();
        }
        return mappings;
    }

    private static String resolveColumnName(Field field) {
        var annotation = field.getAnnotation(CsvColumn.class);
        return annotation != null ? annotation.value() : field.getName();
    }

    private static int findHeaderIndex(List<String> headers, String columnName) {
        for (int i = 0; i < headers.size(); i++) {
            if (headers.get(i).equalsIgnoreCase(columnName)) {
                return i;
            }
        }
        return -1;
    }

    private static <T> T createInstance(Class<T> type, List<ColumnMapping> mappings, List<String> values) {
        try {
            var instance = type.getDeclaredConstructor().newInstance();
            for (var mapping : mappings) {
                if (mapping.index >= values.size()) continue;
                var raw = values.get(mapping.index);
                setValue(instance, mapping.field, raw);
            }
            return instance;
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to create instance of " + type, e);
        }
    }

    private static void setValue(Object instance, Field field, String raw) throws ReflectiveOperationException {
        var setterName = "set" + Character.toUpperCase(field.getName().charAt(0))
            + field.getName().substring(1);
        try {
            var setter = findSetter(instance.getClass(), setterName, field.getType());
            if (setter != null) {
                setter.invoke(instance, convert(raw, field.getType()));
                return;
            }
        } catch (NoSuchMethodException e) {
            // fall through
        }
        field.setAccessible(true);
        field.set(instance, convert(raw, field.getType()));
    }

    private static Method findSetter(Class<?> type, String name, Class<?> fieldType) throws NoSuchMethodException {
        for (var method : type.getMethods()) {
            if (method.getName().equals(name) && method.getParameterCount() == 1) {
                var paramType = method.getParameterTypes()[0];
                if (paramType.isAssignableFrom(boxed(fieldType))) {
                    return method;
                }
            }
        }
        throw new NoSuchMethodException(name);
    }

    // ---- Shared utilities ----

    private static List<String> readLines(String resourcePath) {
        try (var is = CsvLoader.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new IllegalArgumentException("Resource not found: " + resourcePath);
            }
            var reader = new BufferedReader(new InputStreamReader(is));
            var lines = new ArrayList<String>();
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isBlank()) {
                    lines.add(line);
                }
            }
            return lines;
        } catch (IOException e) {
            throw new RuntimeException("Failed to read resource: " + resourcePath, e);
        }
    }

    private static List<String> parseLine(String line) {
        return Arrays.stream(line.split(",", -1))
            .map(String::trim)
            .toList();
    }

    static Object convert(String raw, Class<?> targetType) {
        if (raw.isEmpty()) return null;
        var type = boxed(targetType);
        if (type == String.class) return raw;
        if (type == Integer.class || type == int.class) return Integer.parseInt(raw);
        if (type == Long.class || type == long.class) return Long.parseLong(raw);
        if (type == Double.class || type == double.class) return Double.parseDouble(raw);
        if (type == Boolean.class || type == boolean.class) return Boolean.parseBoolean(raw);
        throw new IllegalArgumentException("Unsupported field type: " + targetType);
    }

    private static Class<?> boxed(Class<?> type) {
        if (!type.isPrimitive()) return type;
        if (type == int.class) return Integer.class;
        if (type == long.class) return Long.class;
        if (type == double.class) return Double.class;
        if (type == boolean.class) return Boolean.class;
        return type;
    }

    private record ColumnMapping(Field field, int index) {
    }
}

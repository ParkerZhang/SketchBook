package com.example.quadstore;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * An in-memory SPOC quadstore backed by integer term IDs and four permutation
 * indexes. All public operations are synchronized so queries see a consistent
 * view while batches or persistence operations are in progress.
 */
public final class QuadStore {
    private static final int QUERY_CACHE_LIMIT = 1_000;
    private static final int SUBJECT = 0;
    private static final int PREDICATE = 1;
    private static final int OBJECT = 2;
    private static final int CONTEXT = 3;

    private final Map<String, Integer> stringToId = new HashMap<>();
    private final Map<Integer, String> idToString = new HashMap<>();
    private final Set<QuadId> quads = new HashSet<>();
    private final List<Index> indices = List.of(
            new Index(SUBJECT, PREDICATE, OBJECT, CONTEXT),
            new Index(PREDICATE, OBJECT, CONTEXT, SUBJECT),
            new Index(OBJECT, CONTEXT, SUBJECT, PREDICATE),
            new Index(CONTEXT, SUBJECT, PREDICATE, OBJECT));
    private final LinkedHashMap<QueryPattern, List<Quad>> queryCache =
            new LinkedHashMap<>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<QueryPattern, List<Quad>> eldest) {
                    return size() > QUERY_CACHE_LIMIT;
                }
            };
    private int nextId;

    public record Quad(String subject, String predicate, String object, String context) {
        public Quad {
            Objects.requireNonNull(subject, "subject");
            Objects.requireNonNull(predicate, "predicate");
            Objects.requireNonNull(object, "object");
            Objects.requireNonNull(context, "context");
        }
    }

    /**
     * A null pattern value means wildcard. Query results are immutable.
     */
    public record QueryPattern(String subject, String predicate, String object, String context) {
    }

    private record QuadId(int subject, int predicate, int object, int context) {
        int valueAt(int position) {
            return switch (position) {
                case SUBJECT -> subject;
                case PREDICATE -> predicate;
                case OBJECT -> object;
                case CONTEXT -> context;
                default -> throw new IllegalArgumentException("Invalid quad position: " + position);
            };
        }

        int[] asArray() {
            return new int[]{subject, predicate, object, context};
        }
    }

    private static final class Index {
        private final int[] order;
        private final Map<Integer, Object> root = new HashMap<>();

        private Index(int... order) {
            this.order = order;
        }

        @SuppressWarnings("unchecked")
        private void add(QuadId quad) {
            Map<Integer, Object> level = root;
            for (int depth = 0; depth < order.length - 1; depth++) {
                int key = quad.valueAt(order[depth]);
                level = (Map<Integer, Object>) level.computeIfAbsent(key, ignored -> new HashMap<>());
            }
            int key = quad.valueAt(order[order.length - 1]);
            ((Set<QuadId>) level.computeIfAbsent(key, ignored -> new HashSet<>())).add(quad);
        }

        @SuppressWarnings("unchecked")
        private void remove(QuadId quad) {
            removeFrom(root, quad, 0);
        }

        @SuppressWarnings("unchecked")
        private boolean removeFrom(Map<Integer, Object> level, QuadId quad, int depth) {
            int key = quad.valueAt(order[depth]);
            if (depth == order.length - 1) {
                Set<QuadId> values = (Set<QuadId>) level.get(key);
                values.remove(quad);
                if (values.isEmpty()) {
                    level.remove(key);
                }
                return level.isEmpty();
            }

            Map<Integer, Object> child = (Map<Integer, Object>) level.get(key);
            if (removeFrom(child, quad, depth + 1)) {
                level.remove(key);
            }
            return level.isEmpty();
        }

        @SuppressWarnings("unchecked")
        private void collect(int[] constraints, int depth, Map<Integer, Object> level, List<QuadId> result) {
            if (depth == order.length - 1) {
                int required = constraints[order[depth]];
                if (required >= 0) {
                    Set<QuadId> values = (Set<QuadId>) level.get(required);
                    if (values != null) {
                        result.addAll(values);
                    }
                } else {
                    for (Object values : level.values()) {
                        result.addAll((Set<QuadId>) values);
                    }
                }
                return;
            }

            int required = constraints[order[depth]];
            if (required >= 0) {
                Map<Integer, Object> child = (Map<Integer, Object>) level.get(required);
                if (child != null) {
                    collect(constraints, depth + 1, child, result);
                }
                return;
            }
            for (Object child : level.values()) {
                collect(constraints, depth + 1, (Map<Integer, Object>) child, result);
            }
        }

        private List<QuadId> find(int[] constraints) {
            List<QuadId> result = new ArrayList<>();
            collect(constraints, 0, root, result);
            return result;
        }

        private void clear() {
            root.clear();
        }
    }

    public synchronized int size() {
        return quads.size();
    }

    public synchronized boolean isEmpty() {
        return quads.isEmpty();
    }

    public synchronized void add(String subject, String predicate, String object, String context) {
        if (addQuad(new Quad(subject, predicate, object, context))) {
            queryCache.clear();
        }
    }

    public synchronized void batchAdd(Collection<Quad> values) {
        Objects.requireNonNull(values, "values");
        boolean changed = false;
        try {
            for (Quad quad : values) {
                changed |= addQuad(Objects.requireNonNull(quad, "quad"));
            }
        } finally {
            if (changed) {
                queryCache.clear();
            }
        }
    }

    public synchronized void remove(String subject, String predicate, String object, String context) {
        Quad quad = new Quad(subject, predicate, object, context);
        if (removeQuad(quad)) {
            queryCache.clear();
        }
    }

    public synchronized void batchRemove(Collection<Quad> values) {
        Objects.requireNonNull(values, "values");
        boolean changed = false;
        try {
            for (Quad quad : values) {
                changed |= removeQuad(Objects.requireNonNull(quad, "quad"));
            }
        } finally {
            if (changed) {
                queryCache.clear();
            }
        }
    }

    public synchronized void update(
            String subject, String predicate, String oldObject, String newObject, String context) {
        Quad oldQuad = new Quad(subject, predicate, oldObject, context);
        Quad newQuad = new Quad(subject, predicate, newObject, context);
        boolean changed = false;
        try {
            changed = removeQuad(oldQuad);
            changed |= addQuad(newQuad);
        } finally {
            if (changed) {
                queryCache.clear();
            }
        }
    }

    public synchronized List<Quad> query() {
        return query(new QueryPattern(null, null, null, null));
    }

    public synchronized List<Quad> query(String subject, String predicate, String object, String context) {
        return query(new QueryPattern(subject, predicate, object, context));
    }

    public synchronized List<Quad> query(QueryPattern pattern) {
        Objects.requireNonNull(pattern, "pattern");
        List<Quad> cached = queryCache.get(pattern);
        if (cached != null) {
            return cached;
        }

        int[] constraints = {
                findId(pattern.subject()),
                findId(pattern.predicate()),
                findId(pattern.object()),
                findId(pattern.context())
        };
        for (int position = 0; position < constraints.length; position++) {
            if (constraints[position] == -2) {
                List<Quad> empty = List.of();
                queryCache.put(pattern, empty);
                return empty;
            }
        }

        List<QuadId> matches;
        int leadingPosition = firstConstrainedPosition(constraints);
        if (leadingPosition < 0) {
            matches = new ArrayList<>(quads);
        } else {
            matches = indexForLeadingPosition(leadingPosition).find(constraints);
        }

        List<Quad> result = new ArrayList<>(matches.size());
        for (QuadId match : matches) {
            result.add(toQuad(match));
        }
        List<Quad> immutableResult = List.copyOf(result);
        queryCache.put(pattern, immutableResult);
        return immutableResult;
    }

    public synchronized void clear() {
        quads.clear();
        stringToId.clear();
        idToString.clear();
        nextId = 0;
        indices.forEach(Index::clear);
        queryCache.clear();
    }

    /**
     * Writes one four-string JSON array per line without materializing the full
     * store or output document in memory.
     */
    public synchronized void saveToFile(Path path) throws IOException {
        Objects.requireNonNull(path, "path");
        try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            Iterator<QuadId> iterator = quads.iterator();
            while (iterator.hasNext()) {
                writeQuad(writer, toQuad(iterator.next()));
                if (iterator.hasNext()) {
                    writer.newLine();
                }
            }
        }
    }

    public void saveToFile(String filename) throws IOException {
        saveToFile(Path.of(filename));
    }

    /**
     * Loads JSONL quads and legacy JSON arrays of quads. A missing file produces
     * an empty store, matching the original implementation's behavior.
     */
    public static QuadStore loadFromFile(Path path) throws IOException {
        Objects.requireNonNull(path, "path");
        QuadStore store = new QuadStore();
        if (Files.notExists(path)) {
            System.err.println("Warning: " + path + " does not exist. Created an empty QuadStore.");
            return store;
        }
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String firstLine;
            do {
                firstLine = reader.readLine();
            } while (firstLine != null && firstLine.isBlank());
            if (firstLine == null) {
                return store;
            }
            String firstToken = firstLine.stripLeading();
            if (isLegacyArray(firstToken)) {
                StringBuilder content = new StringBuilder(firstLine);
                String line;
                while ((line = reader.readLine()) != null) {
                    content.append('\n').append(line);
                }
                store.batchAdd(parseLegacyArray(content.toString()));
            } else {
                store.batchAdd(List.of(parseQuad(firstLine)));
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.isBlank()) {
                        store.batchAdd(List.of(parseQuad(line)));
                    }
                }
            }
        } catch (IllegalArgumentException exception) {
            throw new IOException("Invalid quadstore data in " + path + ": " + exception.getMessage(), exception);
        }
        return store;
    }

    public static QuadStore loadFromFile(String filename) throws IOException {
        return loadFromFile(Path.of(filename));
    }

    private boolean addQuad(Quad quad) {
        QuadId id = new QuadId(getId(quad.subject()), getId(quad.predicate()),
                getId(quad.object()), getId(quad.context()));
        if (!quads.add(id)) {
            return false;
        }
        indices.forEach(index -> index.add(id));
        return true;
    }

    private boolean removeQuad(Quad quad) {
        Integer subject = stringToId.get(quad.subject());
        Integer predicate = stringToId.get(quad.predicate());
        Integer object = stringToId.get(quad.object());
        Integer context = stringToId.get(quad.context());
        if (subject == null || predicate == null || object == null || context == null) {
            return false;
        }
        QuadId id = new QuadId(subject, predicate, object, context);
        if (!quads.remove(id)) {
            return false;
        }
        indices.forEach(index -> index.remove(id));
        return true;
    }

    private int getId(String value) {
        Integer id = stringToId.get(value);
        if (id != null) {
            return id;
        }
        int newId = nextId;
        nextId = Math.incrementExact(nextId);
        stringToId.put(value, newId);
        idToString.put(newId, value);
        return newId;
    }

    private int findId(String value) {
        if (value == null) {
            return -1;
        }
        Integer id = stringToId.get(value);
        return id == null ? -2 : id;
    }

    private Quad toQuad(QuadId id) {
        return new Quad(idToString.get(id.subject()), idToString.get(id.predicate()),
                idToString.get(id.object()), idToString.get(id.context()));
    }

    private static int firstConstrainedPosition(int[] constraints) {
        for (int position = 0; position < constraints.length; position++) {
            if (constraints[position] >= 0) {
                return position;
            }
        }
        return -1;
    }

    private Index indexForLeadingPosition(int position) {
        for (Index index : indices) {
            if (index.order[0] == position) {
                return index;
            }
        }
        throw new IllegalStateException("No index for position " + position);
    }

    private static boolean isLegacyArray(String firstLine) {
        int position = 1;
        while (position < firstLine.length() && Character.isWhitespace(firstLine.charAt(position))) {
            position++;
        }
        return position == firstLine.length()
                || firstLine.charAt(position) == '['
                || firstLine.charAt(position) == ']';
    }

    private static List<Quad> parseLegacyArray(String json) {
        JsonCursor cursor = new JsonCursor(json);
        cursor.expect('[');
        List<Quad> values = new ArrayList<>();
        cursor.skipWhitespace();
        if (cursor.consume(']')) {
            cursor.expectEnd();
            return values;
        }
        do {
            values.add(cursor.readQuad());
            cursor.skipWhitespace();
        } while (cursor.consume(','));
        cursor.expect(']');
        cursor.expectEnd();
        return values;
    }

    private static Quad parseQuad(String jsonLine) {
        JsonCursor cursor = new JsonCursor(jsonLine);
        Quad quad = cursor.readQuad();
        cursor.expectEnd();
        return quad;
    }

    private static void writeQuad(BufferedWriter writer, Quad quad) throws IOException {
        writer.write('[');
        writeJsonString(writer, quad.subject());
        writer.write(',');
        writeJsonString(writer, quad.predicate());
        writer.write(',');
        writeJsonString(writer, quad.object());
        writer.write(',');
        writeJsonString(writer, quad.context());
        writer.write(']');
    }

    private static void writeJsonString(BufferedWriter writer, String value) throws IOException {
        writer.write('"');
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            switch (character) {
                case '"' -> writer.write("\\\"");
                case '\\' -> writer.write("\\\\");
                case '\b' -> writer.write("\\b");
                case '\f' -> writer.write("\\f");
                case '\n' -> writer.write("\\n");
                case '\r' -> writer.write("\\r");
                case '\t' -> writer.write("\\t");
                default -> {
                    if (character < 0x20) {
                        writer.write(String.format("\\u%04x", (int) character));
                    } else {
                        writer.write(character);
                    }
                }
            }
        }
        writer.write('"');
    }

    private static final class JsonCursor {
        private final String input;
        private int position;

        private JsonCursor(String input) {
            this.input = input;
        }

        private Quad readQuad() {
            expect('[');
            String[] terms = new String[4];
            for (int index = 0; index < terms.length; index++) {
                terms[index] = readString();
                skipWhitespace();
                if (index < terms.length - 1) {
                    expect(',');
                }
            }
            expect(']');
            return new Quad(terms[0], terms[1], terms[2], terms[3]);
        }

        private String readString() {
            skipWhitespace();
            expect('"');
            StringBuilder value = new StringBuilder();
            while (position < input.length()) {
                char character = input.charAt(position++);
                if (character == '"') {
                    return value.toString();
                }
                if (character < 0x20) {
                    throw error("Unescaped control character in string");
                }
                if (character != '\\') {
                    value.append(character);
                    continue;
                }
                if (position == input.length()) {
                    throw error("Incomplete escape sequence");
                }
                char escape = input.charAt(position++);
                switch (escape) {
                    case '"', '\\', '/' -> value.append(escape);
                    case 'b' -> value.append('\b');
                    case 'f' -> value.append('\f');
                    case 'n' -> value.append('\n');
                    case 'r' -> value.append('\r');
                    case 't' -> value.append('\t');
                    case 'u' -> value.append(readUnicodeEscape());
                    default -> throw error("Invalid escape sequence");
                }
            }
            throw error("Unterminated string");
        }

        private char readUnicodeEscape() {
            if (position + 4 > input.length()) {
                throw error("Incomplete Unicode escape");
            }
            try {
                char value = (char) Integer.parseInt(input.substring(position, position + 4), 16);
                position += 4;
                return value;
            } catch (NumberFormatException exception) {
                throw error("Invalid Unicode escape");
            }
        }

        private void expect(char expected) {
            skipWhitespace();
            if (position >= input.length() || input.charAt(position) != expected) {
                throw error("Expected '" + expected + "'");
            }
            position++;
        }

        private boolean consume(char expected) {
            skipWhitespace();
            if (position < input.length() && input.charAt(position) == expected) {
                position++;
                return true;
            }
            return false;
        }

        private void skipWhitespace() {
            while (position < input.length() && Character.isWhitespace(input.charAt(position))) {
                position++;
            }
        }

        private void expectEnd() {
            skipWhitespace();
            if (position != input.length()) {
                throw error("Unexpected trailing content");
            }
        }

        private IllegalArgumentException error(String message) {
            return new IllegalArgumentException(message + " at character " + position);
        }
    }
}

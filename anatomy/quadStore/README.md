# Java QuadStore

A lightweight, in-memory knowledge-graph store inspired by [mmmayo13/quadstore](https://github.com/mmmayo13/quadstore). Each fact is a `(subject, predicate, object, context)` quad. Terms are interned to integer IDs, and SPOC, POCS, OCSP, and CSPO indexes support filtered lookup from any dimension.

## Build and run

Requires Java 17 and Maven.

```sh
mvn test
mvn package
java -jar target/quadstore-1.0.0.jar
```

To also persist the example data:

```sh
java -jar target/quadstore-1.0.0.jar graph.jsonl
```

## Run the RAG application

The `rag` command implements the linked project's retrieval flow: it retrieves
high-priority facts from a small knowledge graph, optional NBA statistics from
JSONL, and supporting text using cosine similarity over Ollama embeddings. It
then sends the question and prioritized context to Ollama for an answer.

Start Ollama, then pull both a chat model and an embedding model:

```sh
ollama pull llama3.2
ollama pull nomic-embed-text
```

Run a question with the optional stats file from the linked project:

```sh
curl -L https://raw.githubusercontent.com/mmmayo13/rag_facts_quadstore/main/nba_stats_2023_quads.jsonl \
  -o nba_stats_2023_quads.jsonl
java -jar target/quadstore-1.0.0.jar rag \
  --stats nba_stats_2023_quads.jsonl \
  "How many points per game did Joel Embiid average?"
```

The default chat model is `llama3.2`, the embedding model is `nomic-embed-text`,
and Ollama is expected at `http://localhost:11434`. Override these with
`--model`, `--embedding-model`, and `--ollama-url`. The stats file defaults to
`nba_stats_2023_quads.jsonl`; if it is missing, the program warns and continues
without Priority 2 data. Only the standard library and Jackson are used; vector
embeddings are generated locally by Ollama and held in memory for the run.

## Extract a knowledge graph from text

The `ingest` command asks a local Ollama model to extract named entities with
types and explicit subject-predicate-object relationships from an unstructured
text file. It stores entity types as `entity is_a type` quads and extracted
relationships as quads in the SPOC store. Each quad records a source context.
Long files are divided into bounded passages before extraction.

```sh
java -jar target/quadstore-1.0.0.jar ingest article.txt \
  --store knowledge_graph.jsonl \
  --context article.txt \
  --model llama3.2
```

The store file is created if it does not exist; otherwise, extracted facts are
added to the existing JSONL store. Duplicate quads are ignored by the store.
The command uses Ollama's JSON response mode and validates the entity/triple
fields before adding them. Extraction is model-generated, so review the facts
before relying on them as authoritative.

Create a sample input article with the included script, then ingest it:

```sh
sh scripts/create-sample-article.sh
java -jar target/quadstore-1.0.0.jar ingest sample-article.txt \
  --store knowledge.jsonl
```

## Query a quadstore from the CLI

Use `query` to list all quads or filter on any combination of dimensions. Omit
a filter to treat that dimension as a wildcard:

```sh
java -jar target/quadstore-1.0.0.jar query knowledge.jsonl \
  --subject "Ada Lovelace" \
  --context article.txt
```

Other filters are `--predicate` and `--object`. For example, to find every fact
where Ada Lovelace is the subject, omit the context option. The CLI prints
matching quads and a result count, or `No matching quads.` when nothing matches.

## Run and debug tests in VS Code

Open this Maven project in VS Code with the Extension Pack for Java installed.
Open `ArticleIngestionTest.java` and use the **Run Test** or **Debug Test**
CodeLens above a test method (or use the Testing view). These tests use a
mock Ollama HTTP endpoint, so debugging them does not require Ollama to run.
The sample article fixture is `src/test/resources/sample-article.txt`.

Run just these article-ingestion tests from a terminal with:

```sh
mvn -Dtest=ArticleIngestionTest test
```

## Use the store

```java
import com.example.quadstore.QuadStore;

var store = new QuadStore();
store.add("LeBron James", "scored", "27.4", "2019");
store.batchAdd(java.util.List.of(
    new QuadStore.Quad("Kevin Durant", "scored", "26.0", "2019"),
    new QuadStore.Quad("Stephen Curry", "scored", "32.0", "2020")
));

var results = store.query(null, "scored", null, "2019");
store.update("LeBron James", "scored", "27.4", "28.0", "2019");
store.remove("Kevin Durant", "scored", "26.0", "2019");
store.saveToFile("graph.jsonl");

var loaded = QuadStore.loadFromFile("graph.jsonl");
```

Pass `null` in a query position to use a wildcard; `query()` returns every quad. `QuadStore.Quad` is the element type used by batch operations. Query results are immutable snapshots. The store synchronizes public operations and caches up to 1,000 query results, invalidating that cache after mutations.

Persistence writes one JSON array of four strings per line and loads that JSONL format incrementally. Legacy JSON files containing an array of quads are also accepted. A missing input file produces an empty store (with a warning); malformed data and other I/O failures throw `IOException`.

# Spring Batch ETL (Java 21)

The job keeps the ETL roles separate:

```text
ItemReader<EtlRecord> -> CompositeItemProcessor<EtlRecord, EtlRecord> -> ItemWriter<EtlRecord>
```

- **Strategy:** `etl.source` selects the reader. Both readers emit the same `EtlRecord`, so the
  processor and writer do not depend on the input source.
- **Composite:** `etlProcessor` chains small processors in order. Add an Ignite enrichment
  `ItemProcessor` to this delegate list when introducing Apache Ignite 2.
- **Batch:** the Spring Batch `Job` and `Step` manage chunking and execution.

The `memoryReader` is an in-memory stand-in for records read from an Ignite query; Apache Ignite
is intentionally not a dependency yet. Replace this reader with an adapter over an Ignite 2 query
cursor, mapping each row to `EtlRecord`. The same composite processor can then enrich or transform
records without coupling the CSV reader to Ignite.

Run the CSV example:

```bash
mvn spring-boot:run
```

Select the in-memory source:

```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--etl.source=memory --etl.output-path=target/ignite-example.csv"
```

The output is written as CSV to `target/etl-output.csv` by default.

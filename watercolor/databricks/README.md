# Local Java Spark pipeline

Java 17/Maven pipeline using Spark `local[*]`, with no Python code. It accepts
daily `data-yyyyMMdd.zip` archives containing `datatype-yyyyMMdd.csv` files,
normalizes them under `data/incoming/<datatype>/`, keeps a separate Parquet
`T/` and `T-1/` per data type, and emits consolidated net-new events.

## Run the sample simulation

```sh
mvn -q package
bash scripts/build-dynamic-type-archives.sh
mvn -q exec:java \
  -Dexec.mainClass=local.example.pipeline.DailyRolloverSimulatorJob \
  -Dexec.args="data/daily-zips data"
```

The sample ZIPs are generated from the fictional daily CSV fixtures in
`testdata/dynamic-types/`. The simulator processes dates in order, displays each
day's results, and asks whether to roll to the next day. Press Enter or `y` to
continue, or `n` to stop and keep the partial results.

Using `data` as the run root writes directly into `data/incoming/`,
`data/serving/`, and `data/outgoing/`. The simulator refuses to overwrite those
directories; use a fresh run root or move existing output before starting.

## Pipeline behavior

- ZIP names must be `data-yyyyMMdd.zip`; each CSV must be named
  `datatype-yyyyMMdd.csv` with the same date. The ZIP job preserves CSV contents.
- Each data type has independent `T/` and `T-1/` Parquet slices. A type absent
  from a day's archive is not changed or deleted.
- `data/pipeline.properties` maps each type to its date column and optional
  business-key columns.
- Net-new Parquet is written under `data/outgoing/<datatype>/net-new-events/`.
- The daily pipeline consolidates that day's net-new records into the single
  CSV file `data/outgoing/net-new-events.csv`, with columns:

  ```text
  eventtype,datatype,field,oldvalue,newvalue
  ```

  `eventtype` is `netnew`; `field` and `newvalue` are pipe-separated and use the
  same field order. `oldvalue` is empty for a new record. Pipes and backslashes
  in values are backslash-escaped. A day without prior slices produces a
  header-only file.

## Re-run the lifecycle scenario

```sh
bash scripts/test-dynamic-types.sh
```

It uses temporary runtime folders and does not overwrite files under `data/`.
The seven-day fixture covers a type starting first, customers joining later,
positions joining later still, and customers discontinuing while their last
T/T-1 slices are retained.

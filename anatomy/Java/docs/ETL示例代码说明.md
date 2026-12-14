# ETL 示例代码说明（com.interview.etl）

本目录是《Java ETL 数据处理面试课程（中文版）》的配套可运行示例。
所有代码位于 `src/main/java/com/interview/etl`，测试位于 `src/test/java/com/interview/etl`。

## 如何运行

```bash
# 编译并运行所有测试
mvn test

# 运行 CSV 端到端 ETL 演示
java -cp target/classes com.interview.etl.app.EtlDemo

# 运行 JDBC(H2) 批量写入 + 分页读取演示
H2=$(ls ~/.m2/repository/com/h2database/h2/*/h2-*.jar | head -1)
java -cp "target/classes:$H2" com.interview.etl.app.JdbcEtlDemo
```

## 代码地图

### model（领域模型）
| 文件 | 说明 |
|---|---|
| `model/Row.java` | 通用有序键值行，ETL 数据的基本载体 |
| `model/Trade.java` | 交易记录 record（金额用 BigDecimal） |

### mapping（数据映射引擎）
| 文件 | 说明 |
|---|---|
| `mapping/MappingType.java` | 映射类型：DIRECT/CONSTANT/CONCAT/LOOKUP/DERIVED/CONDITIONAL |
| `mapping/FieldMapping.java` | 一条字段映射（目标字段 + 源字段 + 转换函数） |
| `mapping/Mappings.java` | 映射工厂 DSL：direct/constant/concat/lookup/derived/conditional/upper |
| `mapping/MappingSpec.java` | 映射规格（一组映射） |
| `mapping/MappingEngine.java` | 映射引擎：源 Row -> 目标 Row |

### csv（CSV 读写）
| 文件 | 说明 |
|---|---|
| `csv/CsvParser.java` | RFC4180 风格解析/序列化，支持引号与转义 |
| `csv/CsvReader.java` | 小文件读取（回调） |
| `csv/CsvWriter.java` | 按表头顺序写出 |
| `pipeline/CsvRecordReader.java` | 流式逐行读取（适合大文件） |

### clean（清洗与校验）
| 文件 | 说明 |
|---|---|
| `clean/DataCleaner.java` | 去空格、去空行、去重、日期标准化、金额解析 |
| `clean/Validators.java` | 规则校验：非空、正数、正则匹配 |
| `clean/ValidationError.java` | 校验错误记录 |

### pipeline（管道）
| 文件 | 说明 |
|---|---|
| `pipeline/RecordReader.java` | 抽取接口 |
| `pipeline/RecordProcessor.java` | 转换接口（返回 null 表示跳过） |
| `pipeline/RecordWriter.java` | 加载接口 |
| `pipeline/EtlPipeline.java` | 通用管道，逐条容错 + 统计 |
| `pipeline/PipelineStats.java` | 统计：read/processed/skipped/failed/written |
| `pipeline/CollectingWriter.java` | 内存收集 Writer（测试用） |
| `pipeline/DeduplicatingProcessor.java` | 按主键去重的处理器装饰器 |

### jdbc（数据库）
| 文件 | 说明 |
|---|---|
| `jdbc/JdbcBatchWriter.java` | JDBC 批量写入（addBatch/executeBatch） |
| `jdbc/JdbcPagingReader.java` | JDBC 分页读取（LIMIT ? OFFSET ?） |
| `jdbc/RowMapper.java` | ResultSet -> Row 映射函数 |
| `jdbc/H2Database.java` | H2 内存库辅助（示例/测试） |

### aggregate / reconcile（聚合与对账）
| 文件 | 说明 |
|---|---|
| `aggregate/TradeAggregator.java` | Stream 分组汇总：按账户/代码/计数/Top N |
| `reconcile/Reconciler.java` | 源目标金额对账 |
| `reconcile/ReconResult.java` | 对账结果（缺失、差异、是否平衡） |

### app（演示入口）
| 文件 | 说明 |
|---|---|
| `app/EtlDemo.java` | CSV 端到端：读取→映射→清洗→校验/去重→写出→聚合 |
| `app/JdbcEtlDemo.java` | H2 批量写入 + 分页读取演示 |

## 测试覆盖
共 11 个测试类（约 20+ 用例），覆盖映射、CSV、清洗、校验、管道、去重、JDBC、聚合、对账。

## SQL 示例
见 `docs/sql/etl-examples.sql`：多表连接、窗口函数、差异排查、对账、幂等加载、Upsert、参考数据查找、去重、数据质量统计等。

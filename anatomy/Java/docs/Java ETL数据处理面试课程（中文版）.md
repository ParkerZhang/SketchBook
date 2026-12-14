# Java 开发工程师面试课程（ETL 数据处理 / 数据映射方向）中文版

> 适用岗位：Java Developer – ETL Data Processing / Data Mapping
> 面向对象：已掌握 Java 基础、准备转型或面试数据集成、ETL 开发岗位的工程师。
> 学习方式：先通读每章建立知识框架，再结合代码与 SQL 动手练习，最后用第 11 章的面试题自测。

---

## 学习说明

- 本课程聚焦「Java + 数据处理」的岗位能力：ETL 原理、数据映射、Java 数据处理技术栈、SQL、数据质量、性能优化、金融业务场景。
- 与《Java 入门课程讲义》配合使用：入门讲义打语言基础，本课程补数据工程与面试专项。
- 每章结构：概念 → 关键点 → 代码/示例 → 本章小结。

---

## 第 1 章　ETL 与数据集成概述

### 1.1 什么是 ETL

ETL 是把数据从**源系统**抽取、加工后加载到**目标系统**的过程：

| 阶段 | 英文 | 作用 |
|---|---|---|
| 抽取 | Extract | 从数据库、文件、API、消息队列读取数据 |
| 转换 | Transform | 清洗、映射、聚合、计算、校验 |
| 加载 | Load | 写入数据仓库、数据湖或目标表 |

### 1.2 ETL vs ELT

- **ETL**：先转换再加载，传统数据仓库常用，转换在 ETL 引擎中完成。
- **ELT**：先加载原始数据到目标（如数据湖/云数仓），再用目标库的算力转换，适合大数据与云平台。

### 1.3 相关概念

- **数据仓库（Data Warehouse）**：面向分析、结构化、历史留存。
- **数据湖（Data Lake）**：存原始多种格式数据。
- **数据湖仓（Lakehouse）**：湖 + 仓融合。
- **数据集市（Data Mart）**：面向部门的小型仓库。

### 1.4 批处理 vs 流处理

- **批处理（Batch）**：定时处理成批数据（如每日对账）。
- **流处理（Streaming）**：持续处理实时数据（如 Kafka + Flink）。

**本章小结**：ETL 的核心是「抽取—转换—加载」；要分清 ETL/ELT、批处理/流处理的适用场景。

---

## 第 2 章　数据映射（Data Mapping）详解

> 这是本岗位最核心的能力之一，面试高频。

### 2.1 什么是数据映射

数据映射是定义**源数据字段**如何对应并转换到**目标数据字段**的规则集合，通常体现为一份**映射文档（mapping specification）**。

### 2.2 映射的类型

| 类型 | 说明 | 示例 |
|---|---|---|
| 一对一 | 源字段直接对应目标字段 | `src.customer_id → tgt.cust_id` |
| 一对多 | 一个源字段拆分到多个目标字段 | `fullName → firstName + lastName` |
| 多对一 | 多个源字段合并 | `firstName + lastName → fullName` |
| 查找映射（Lookup） | 通过参考表翻译编码 | `country_code=US → country_name=美国` |
| 聚合映射 | 汇总计算 | `sum(amount) group by account` |
| 派生/计算 | 由公式计算 | `price * qty → total` |
| 条件映射 | 按条件取值 | `if status='A' then 'Active'` |

### 2.3 常见转换规则

- **清洗**：去空格、统一大小写、去重。
- **标准化**：日期格式（`yyyy-MM-dd`）、金额精度、编码（UTF-8）。
- **派生**：生成代理键（surrogate key）、计算指标。
- **查找**：关联参考数据（reference data）。
- **连接**：源表之间 join。
- **聚合**：分组汇总。

### 2.4 映射文档示例

| 目标字段 | 源字段 | 转换规则 | 备注 |
|---|---|---|---|
| `cust_id` | `customer_id` | 直接映射 | 主键 |
| `full_name` | `first_name`, `last_name` | 拼接，去空格 | |
| `country` | `country_code` | 查找国家参考表 | |
| `total_amount` | `amount`, `qty` | `amount * qty` | 保留 2 位 |
| `load_date` | — | 取当前批次日期 | 审计字段 |

### 2.5 数据血缘（Data Lineage）

记录数据从源到目标的流转路径，用于影响分析、问题排查与合规审计。

**本章小结**：数据映射是 ETL 的「翻译规则」；要能读懂并编写映射文档，理解各类转换规则。

---

## 第 3 章　Java 在 ETL 中的技术栈

### 3.1 核心 Java 能力

- **集合框架**：`List`、`Map`、`Set` 组织数据；`HashMap` 做查找/去重。
- **Stream API**：`filter`、`map`、`groupingBy`、`collect` 做转换聚合。
- **I/O 与 NIO**：大文件流式读取，避免一次性载入内存。
- **并发**：线程池、`CompletableFuture`、`BlockingQueue` 提高吞吐。
- **异常处理**：坏数据隔离、重试、记录错误行。

### 3.2 数据库访问（JDBC）

```java
try (Connection conn = dataSource.getConnection();
     PreparedStatement ps = conn.prepareStatement(
         "INSERT INTO target(cust_id, full_name) VALUES (?, ?)")) {
    for (Customer c : customers) {
        ps.setString(1, c.getId());
        ps.setString(2, c.getFullName());
        ps.addBatch();
    }
    ps.executeBatch();
}
```

关键点：**批量提交（batch）**远快于逐条插入；用 `try-with-resources` 管理资源。

### 3.3 常见文件格式

| 格式 | 特点 | 常用库 |
|---|---|---|
| CSV | 简单、表格化 | OpenCSV、Apache Commons CSV |
| JSON | 灵活、嵌套 | Jackson、Gson |
| XML | 结构化、冗长 | JAXB、Jackson XML |
| Parquet | 列式、压缩、适合大数据 | Apache Parquet |
| Avro | 带 schema、序列化 | Apache Avro |

### 3.4 代码示例：用 Stream 做转换聚合

```java
Map<String, Double> totalByAccount =
    transactions.stream()
        .filter(t -> t.getAmount() > 0)
        .collect(Collectors.groupingBy(
            Transaction::getAccountId,
            Collectors.summingDouble(Transaction::getAmount)));
```

**本章小结**：Java ETL 的能力核心是「集合 + Stream + I/O + JDBC + 并发」；要熟悉常见文件格式及解析库。

---

## 第 4 章　常用 ETL 框架与工具

### 4.1 Spring Batch（Java 生态最常用）

- 模型：`Job → Step → ItemReader / ItemProcessor / ItemWriter`。
- 优势：分块（chunk）处理、事务管理、重启/断点续传、监控。
- 适合：企业级批处理 ETL。

```java
@Bean
public Step importStep(ItemReader<Row> reader,
                       ItemProcessor<Row, Target> processor,
                       ItemWriter<Target> writer) {
    return new StepBuilder("importStep", jobRepository)
        .<Row, Target>chunk(1000, transactionManager)
        .reader(reader)
        .processor(processor)
        .writer(writer)
        .build();
}
```

### 4.2 Apache Camel

- 基于企业集成模式（EIP）的路由框架，适合系统间数据集成。
- 用路由连接文件、数据库、JMS、HTTP 等端点。

### 4.3 Apache NiFi

- 可视化数据流工具，适合拖拽式 ETL / 数据管道。

### 4.4 Apache Airflow

- 任务调度与编排（Python 编写 DAG），常与 Spark/数据库配合。

### 4.5 Apache Spark / Flink

- **Spark**：大规模批处理与结构化数据 ETL（Spark SQL / DataFrame）。
- **Flink**：实时流处理。

### 4.6 Kafka

- 分布式消息队列，用于流式数据的抽取与解耦。

### 4.7 商业工具

Informatica PowerCenter、IBM DataStage、Talend、Pentaho Data Integration（Kettle）——传统金融/企业常见，面试可能要求**工具概念层面的理解**。

**本章小结**：Spring Batch 是 Java 岗位重点；Spark/Kafka 对应大数据；商业工具了解概念与映射思想即可。

---

## 第 5 章　数据转换与清洗

### 5.1 常见清洗任务

- 去除首尾空格、空行。
- 统一大小写、统一编码。
- 缺失值处理（填充默认值 / 丢弃 / 标记）。
- 去重（按业务主键）。
- 格式标准化（日期、金额、电话号码）。
- 类型转换与校验（字符串 → 数字 / 日期）。

### 5.2 代码示例：清洗 + 校验

```java
public Optional<Target> transform(Row row) {
    String id = row.get("id").trim();
    if (id.isEmpty()) return Optional.empty();       // 丢弃坏数据

    double amount;
    try {
        amount = Double.parseDouble(row.get("amount").trim());
    } catch (NumberFormatException e) {
        return Optional.empty();                      // 记录到错误表
    }
    String date = normalizeDate(row.get("date"));     // 统一 yyyy-MM-dd
    return Optional.of(new Target(id, amount, date));
}
```

### 5.3 坏数据处理策略

- 跳过并记录到错误表（最常见）。
- 置默认值继续。
- 整批失败（严格要求场景）。
- 重试 + 死信队列（流式）。

**本章小结**：清洗是保证数据质量的第一步；要能设计坏数据的容错与隔离策略。

---

## 第 6 章　数据库与 SQL 技能

### 6.1 必备 SQL

```sql
-- 多表连接
SELECT c.cust_id, c.name, SUM(t.amount) AS total
FROM customer c
JOIN transaction t ON t.cust_id = c.cust_id
WHERE t.trade_date >= DATE '2026-01-01'
GROUP BY c.cust_id, c.name
HAVING SUM(t.amount) > 1000
ORDER BY total DESC;
```

### 6.2 窗口函数（高频）

```sql
SELECT cust_id, trade_date, amount,
       SUM(amount) OVER (PARTITION BY cust_id ORDER BY trade_date) AS running_total,
       ROW_NUMBER() OVER (PARTITION BY cust_id ORDER BY amount DESC) AS rn
FROM transaction;
```

### 6.3 批量与性能

- 使用 `executeBatch()` 批量写入。
- `INSERT ... SELECT` 减少应用层往返。
- 合理使用索引；避免 `SELECT *`。
- 大批量更新考虑分区表、临时表 + 合并。

### 6.4 事务与隔离级别

- 原子性、一致性、隔离性、持久性（ACID）。
- 隔离级别：读未提交 / 读已提交 / 可重复读 / 串行化。
- ETL 场景注意**幂等**与**重复运行**安全。

**本章小结**：SQL 是 ETL 面试硬技能；重点掌握 JOIN、GROUP BY、窗口函数、批量操作与事务。

---

## 第 7 章　构建一个 ETL 管道（Java 实战）

### 7.1 总体设计

```
Source (DB/CSV/API)
      │  Extract
      ▼
 Reader  ──►  Processor（清洗/映射/校验）  ──►  Writer（批量写目标）
      │                                         │
      └────────── 错误行 ──►  Error Table / Log ─┘
```

### 7.2 分块与流式处理原则

- **不要一次性把大文件读入内存**；按行/按块（chunk）处理。
- 使用 `BufferedReader` + 逐行读取。
- 每 N 条批量 flush 一次。

```java
try (BufferedReader br = Files.newBufferedReader(path, StandardCharsets.UTF_8);
     BufferedWriter err = Files.newBufferedWriter(Path.of("errors.csv"))) {
    String line;
    int batch = 0;
    while ((line = br.readLine()) != null) {
        if (line.isBlank()) continue;
        try {
            Target t = map(line);        // 映射 + 清洗
            writer.add(t);               // 进入批次
            if (++batch % 1000 == 0) {
                writer.flushBatch();
            }
        } catch (Exception e) {
            err.write(line + " # " + e.getMessage());
            err.newLine();
        }
    }
    writer.flushBatch();                 // 收尾
}
```

### 7.3 关键设计要点

| 要点 | 说明 |
|---|---|
| 幂等性 | 同一批次重复执行，结果一致（用主键 upsert / 先删后插） |
| 事务边界 | 每批一个事务，兼顾性能与一致性 |
| 断点续传 | 记录已处理偏移/水位（watermark） |
| 可观测性 | 记录读取/成功/失败条数、耗时 |
| 配置化映射 | 映射规则外置（配置/元数据驱动），减少硬编码 |

**本章小结**：能画出 ETL 管道结构，并讲清分块、幂等、事务、续传、错误隔离等要点。

---

## 第 8 章　数据质量与监控

### 8.1 数据质量维度

- 完整性、准确性、一致性、唯一性、及时性、有效性。

### 8.2 校验规则示例

- 非空校验、主键唯一校验。
- 值域校验（状态码 ∈ {A, B, C}）。
- 格式校验（日期、金额）。
- 参照完整性（外键存在于参考表）。
- 行数校验（源/目标条数对比）。

### 8.3 对账（Reconciliation）

金融场景核心：比对源与目标的记录数与金额合计，差异要能定位到具体记录。

### 8.4 监控与日志

- 记录批次 ID、开始/结束时间、处理条数、失败数。
- 失败告警（邮件/监控系统）。
- 死信队列（流式坏数据）。

**本章小结**：数据质量靠规则校验 + 对账 + 监控共同保障；面试要能说出可落地的校验方案。

---

## 第 9 章　性能优化

### 9.1 常见瓶颈

- 逐条数据库操作（应改批量）。
- 一次性载入大文件（应流式）。
- 频繁对象创建与字符串拼接（用 `StringBuilder`）。
- 缺少索引、全表扫描。
- 单线程处理（可并行分片）。

### 9.2 优化手段

| 手段 | 说明 |
|---|---|
| 批量写入 | `addBatch` / `executeBatch`，几百~几千条一批 |
| 流式读取 | `BufferedReader`、分页查询 |
| 并行处理 | 线程池 / 分片（按主键区间） |
| 连接池 | 复用数据库连接 |
| 合理索引 | 加速查找，避免过多索引影响写入 |
| 压缩与列式 | Parquet 等减少 I/O |

### 9.3 分页抽取示例

```java
int pageSize = 5000, offset = 0;
while (true) {
    List<Row> page = source.fetch(offset, pageSize);
    if (page.isEmpty()) break;
    process(page);
    offset += pageSize;
}
```

**本章小结**：性能优化围绕「减少往返、批量化、流式、并行」；要能根据场景选择策略。

---

## 第 10 章　金融场景 ETL（Prime Brokerage 等）

### 10.1 常见数据类型

- **交易数据（Trades）**：成交、价格、数量、方向。
- **持仓数据（Positions）**：账户持仓、市值。
- **参考数据（Reference Data）**：客户、证券、币种、国家。
- **公司行为（Corporate Actions）**：分红、拆股。

### 10.2 典型映射场景

- 券商内部代码 ↔ 外部 ISIN/CUSIP 映射。
- 币种代码标准化（USD/CNY）。
- 账户到客户层级映射。
- 金额精度与汇率换算。

### 10.3 对账与合规

- T+1 交易对账、持仓对账。
- 数据可追溯（审计字段：批次号、加载时间、来源系统）。
- 敏感数据脱敏与访问控制。

### 10.4 面试回答模板

> 「面对一份 source-to-target mapping specification，我会先梳理源字段含义与业务规则，
> 定义每列的转换逻辑（直接/查找/派生/聚合），确认主键与去重规则、金额精度、日期格式、
> 编码与空值处理；然后用可配置的映射引擎实现，配套校验与对账，并保证幂等和可重跑。」

**本章小结**：金融 ETL 强调准确性、可追溯、对账与合规；结合业务的映射讲解最加分。

---

## 第 11 章　面试问题与参考答案

### 11.1 概念题

1. **ETL 和 ELT 的区别？**
   - ETL 在加载前转换（传统仓库）；ELT 先加载后用目标库算力转换（云/大数据）。
2. **什么是数据映射？**
   - 定义源字段到目标字段的对应与转换规则，通常形成映射文档。
3. **如何保证 ETL 幂等？**
   - 用业务主键 upsert、先删后插、批次水位记录、去重。
4. **坏数据怎么处理？**
   - 隔离到错误表/死信队列，记录原因，主流程继续。
5. **如何保证数据质量？**
   - 校验规则 + 对账 + 监控告警 + 审计字段。

### 11.2 Java 编程题

- 用 Stream 实现「按账户汇总交易金额」。
- 写一个 CSV 读取 + 清洗 + 批量写的工具方法。
- 实现一个带重试的数据库批量写入。
- 找出并修复「逐条插入导致慢」的代码。

### 11.3 SQL 题

- 多表 JOIN + 分组统计 Top N。
- 用窗口函数计算累计金额、排名。
- 找出源表有、目标表缺的记录（`LEFT JOIN ... WHERE ... IS NULL`）。

### 11.4 系统设计题

- 设计一个每日交易数据 ETL 管道（源 → 映射 → 校验 → 加载 → 对账）。
- 设计支持断点续传与幂等的批量任务。
- 设计大文件（>1GB）的安全处理方案。

### 11.5 行为题

- 讲一次你发现并修复数据错误的经历（STAR 法：情境/任务/行动/结果）。
- 如何在期限紧张时保证数据正确性？

**本章小结**：概念题要简洁准确；编程题展示批量化与容错；设计题讲清结构、幂等、校验、对账。

---

## 第 12 章　学习路线与练习

### 12.1 4 周计划

| 周 | 内容 |
|---|---|
| 第 1 周 | ETL 概念、数据映射、SQL 复习 |
| 第 2 周 | Java 数据处理：Stream、I/O、JDBC 批量、Spring Batch |
| 第 3 周 | 清洗/校验/对账、性能优化、构建完整管道 |
| 第 4 周 | 金融场景 + 面试题模拟 + 项目复盘 |

### 12.2 建议动手项目

1. 从 CSV 读取交易数据 → 映射 + 清洗 → 批量写入数据库 → 输出对账报告。
2. 用 Spring Batch 实现一个带断点续传的导入作业。
3. 用 Stream 实现多维度聚合统计。
4. 设计一份 source-to-target 映射文档并实现配置化解析。

### 12.3 加分项

- 熟悉 Spring Batch / Camel 源码或原理。
- 了解 Parquet/Avro 与大数据生态（Spark）。
- 熟悉 Kafka 流式处理与死信队列。
- 能把业务规则讲清楚（映射、对账、审计）。

---

## 附：本仓库相关文件

- `docs/Java入门课程讲义（中文版）.md` —— Java 语言基础
- `docs/Java ETL数据处理面试课程（中文版）.md` —— 本课程
- `src/main/java/com/interview/java21/` —— 配套示例代码

> 说明：本课程为原创中文学习资料，用于系统地准备 ETL 数据处理 / 数据映射方向的 Java 开发面试。

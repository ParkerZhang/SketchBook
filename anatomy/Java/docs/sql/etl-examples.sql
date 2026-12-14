-- ============================================================
-- ETL / 数据映射 常用 SQL 示例
-- ============================================================

-- 1. 多表连接 + 分组汇总（按客户汇总交易金额）
SELECT c.cust_id,
       c.name,
       SUM(t.amount) AS total_amount
FROM customer c
JOIN trade t ON t.cust_id = c.cust_id
WHERE t.trade_date >= DATE '2026-01-01'
GROUP BY c.cust_id, c.name
HAVING SUM(t.amount) > 1000
ORDER BY total_amount DESC;

-- 2. 窗口函数：每个客户的累计金额与金额排名
SELECT cust_id,
       trade_date,
       amount,
       SUM(amount) OVER (PARTITION BY cust_id ORDER BY trade_date) AS running_total,
       ROW_NUMBER() OVER (PARTITION BY cust_id ORDER BY amount DESC) AS amount_rank
FROM trade;

-- 3. 找出「源表有、目标表缺」的记录（映射遗漏排查）
SELECT s.trade_id
FROM source_trade s
LEFT JOIN target_trade t ON t.trade_id = s.trade_id
WHERE t.trade_id IS NULL;

-- 4. 对账：比对各账户源/目标金额差异
SELECT s.account_id,
       s.total AS source_total,
       t.total AS target_total,
       s.total - t.total AS diff
FROM (SELECT account_id, SUM(amount) AS total FROM source_trade GROUP BY account_id) s
JOIN (SELECT account_id, SUM(amount) AS total FROM target_trade GROUP BY account_id) t
  ON s.account_id = t.account_id
WHERE s.total <> t.total;

-- 5. 幂等加载：先删后插（按批次日期）
DELETE FROM target_trade WHERE load_date = DATE '2026-11-08';
INSERT INTO target_trade (trade_id, account_id, amount, load_date)
SELECT trade_id, account_id, amount, DATE '2026-11-08'
FROM source_trade
WHERE trade_date = DATE '2026-11-08';

-- 6. Upsert（PostgreSQL 语法示例）
INSERT INTO target_trade (trade_id, account_id, amount)
VALUES (?, ?, ?)
ON CONFLICT (trade_id)
DO UPDATE SET account_id = EXCLUDED.account_id,
              amount = EXCLUDED.amount;

-- 7. 参考数据查找（源编码 -> 目标名称）
SELECT s.trade_id,
       COALESCE(r.name, '未知') AS country_name
FROM source_trade s
LEFT JOIN ref_country r ON r.code = UPPER(TRIM(s.country_code));

-- 8. 去重：按业务主键保留最新一条
SELECT *
FROM (
    SELECT t.*,
           ROW_NUMBER() OVER (PARTITION BY trade_id ORDER BY updated_at DESC) AS rn
    FROM source_trade t
) x
WHERE rn = 1;

-- 9. 数据质量校验：统计空值与异常值
SELECT
    SUM(CASE WHEN trade_id IS NULL OR TRIM(trade_id) = '' THEN 1 ELSE 0 END) AS null_id,
    SUM(CASE WHEN amount <= 0 THEN 1 ELSE 0 END) AS non_positive_amount,
    COUNT(*) AS total_rows
FROM source_trade;

-- 10. 批量装载（再次强调：应用层应使用 JDBC batch）
-- 应用层示例见 JdbcBatchWriter：addBatch() + executeBatch()

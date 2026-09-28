package local.example.pipeline;

import static org.apache.spark.sql.functions.coalesce;
import static org.apache.spark.sql.functions.col;
import static org.apache.spark.sql.functions.lit;
import static org.apache.spark.sql.functions.replace;

import org.apache.spark.sql.Column;

final class SparkColumns {
    private SparkColumns() {}

    static Column of(String fieldName) {
        return col("`" + fieldName.replace("`", "``") + "`");
    }

    static Column pipeEscapedValue(String fieldName) {
        Column value = coalesce(of(fieldName).cast("string"), lit(""));
        value = replace(value, lit("\\"), lit("\\\\"));
        return replace(value, lit("|"), lit("\\|"));
    }

    static String escapePipeValue(String value) {
        return value.replace("\\", "\\\\").replace("|", "\\|");
    }
}

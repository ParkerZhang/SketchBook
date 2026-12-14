package com.interview.etl.pipeline;

/**
 * 管道运行统计。
 */
public record PipelineStats(long read, long processed, long skipped, long failed, long written) {

    public static PipelineStats zero() {
        return new PipelineStats(0, 0, 0, 0, 0);
    }

    @Override
    public String toString() {
        return String.format(
                "PipelineStats{read=%d, processed=%d, skipped=%d, failed=%d, written=%d}",
                read, processed, skipped, failed, written);
    }
}

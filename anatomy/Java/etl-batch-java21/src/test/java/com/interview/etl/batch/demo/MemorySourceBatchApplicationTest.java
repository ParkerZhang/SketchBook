package com.interview.etl.batch.demo;

import org.junit.jupiter.api.Test;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(classes = BatchEtlApplication.class, properties = {
        "spring.batch.job.enabled=false",
        "etl.source=memory",
        "etl.output-path=target/test-memory-output.csv"
})
class MemorySourceBatchApplicationTest {

    @Autowired
    private JobOperator jobOperator;

    @Autowired
    @Qualifier("etlJob")
    private Job etlJob;

    @Test
    void runsMemoryRecordsThroughTheSameProcessorAndWriter() throws Exception {
        var parameters = new JobParametersBuilder()
                .addLong("run.id", System.nanoTime())
                .toJobParameters();

        var execution = jobOperator.start(etlJob, parameters);

        assertEquals(BatchStatus.COMPLETED, execution.getStatus());
        assertEquals(List.of("text", "\"IGNITE FIRST RECORD\"", "\"IGNITE SECOND RECORD\""),
                Files.readAllLines(Path.of("target/test-memory-output.csv")));
    }
}

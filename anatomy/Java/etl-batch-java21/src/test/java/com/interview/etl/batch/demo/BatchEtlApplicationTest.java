package com.interview.etl.batch.demo;

import org.junit.jupiter.api.Test;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(classes = BatchEtlApplication.class, properties = {
        "spring.batch.job.enabled=false",
        "etl.source=csv",
        "etl.output-path=target/test-etl-output.csv"
})
class BatchEtlApplicationTest {

    @Autowired
    private JobOperator jobOperator;

    @Autowired
    @Qualifier("etlJob")
    private Job etlJob;

    @Test
    void runsCsvRecordsThroughTheCompositeProcessor() throws Exception {
        var parameters = new JobParametersBuilder()
                .addLong("run.id", System.nanoTime())
                .toJobParameters();

        var execution = jobOperator.start(etlJob, parameters);
        var stepExecution = execution.getStepExecutions().iterator().next();

        assertEquals(BatchStatus.COMPLETED, execution.getStatus());
        assertEquals(4, stepExecution.getReadCount());
        assertEquals(4, stepExecution.getWriteCount());
        assertEquals(List.of(
                "text",
                "\"你好，汉字世界！\"",
                "\"FIRST RECORD\"",
                "\"SECOND RECORD\"",
                "\"THIRD RECORD\""),
                Files.readAllLines(Path.of("target/test-etl-output.csv")));
    }
}

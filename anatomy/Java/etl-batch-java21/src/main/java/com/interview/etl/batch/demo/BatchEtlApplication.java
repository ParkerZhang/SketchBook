package com.interview.etl.batch.demo;

import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.batch.infrastructure.item.ItemStreamReader;
import org.springframework.batch.infrastructure.item.ItemStreamWriter;
import org.springframework.batch.infrastructure.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.infrastructure.item.file.builder.FlatFileItemWriterBuilder;
import org.springframework.batch.infrastructure.item.support.CompositeItemProcessor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.transaction.PlatformTransactionManager;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

@SpringBootApplication
public class BatchEtlApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(BatchEtlApplication.class, args);
        System.exit(SpringApplication.exit(context));
    }

    @Bean
    Job etlJob(JobRepository jobRepository, Step etlStep) {
        return new JobBuilder("etlJob", jobRepository).start(etlStep).build();
    }

    @Bean
    Step etlStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            @Qualifier("etlReader") ItemReader<EtlRecord> reader,
            ItemProcessor<EtlRecord, EtlRecord> processor,
            ItemStreamWriter<EtlRecord> writer,
            @Value("${etl.batch-size:2}") int batchSize) {
        return new StepBuilder("etlStep", jobRepository)
                .<EtlRecord, EtlRecord>chunk(batchSize)
                .transactionManager(transactionManager)
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .build();
    }

    @Bean
    ItemReader<EtlRecord> etlReader(
            @Value("${etl.source:csv}") String source,
            @Qualifier("csvReader") ItemReader<EtlRecord> csvReader,
            @Qualifier("memoryReader") ItemReader<EtlRecord> memoryReader) {
        return switch (source.toLowerCase(Locale.ROOT)) {
            case "csv" -> csvReader;
            case "memory" -> memoryReader;
            default -> throw new IllegalArgumentException("etl.source must be csv or memory");
        };
    }

    @Bean
    ItemStreamReader<EtlRecord> csvReader(
            ResourceLoader resourceLoader,
            @Value("${etl.input-path:classpath:input.csv}") String inputPath) {
        return new FlatFileItemReaderBuilder<EtlRecord>()
                .name("csvReader")
                .resource(resourceLoader.getResource(inputPath))
                .delimited()
                .names("text")
                .fieldSetMapper(fields -> new EtlRecord(fields.readString("text")))
                .linesToSkip(1)
                .build();
    }

    @Bean
    ItemReader<EtlRecord> memoryReader() {
        Iterator<EtlRecord> records = List.of(
                new EtlRecord("ignite first record"),
                new EtlRecord("ignite second record")).iterator();
        return () -> records.hasNext() ? records.next() : null;
    }

    @Bean
    ItemProcessor<EtlRecord, EtlRecord> etlProcessor() {
        ItemProcessor<EtlRecord, EtlRecord> trim = item -> new EtlRecord(item.text().strip());
        ItemProcessor<EtlRecord, EtlRecord> uppercase =
                item -> new EtlRecord(item.text().toUpperCase(Locale.ROOT));
        return new CompositeItemProcessor<>(List.of(trim, uppercase));
    }

    @Bean
    ItemStreamWriter<EtlRecord> etlWriter(
            @Value("${etl.output-path:target/etl-output.csv}") String outputPath) throws IOException {
        Path path = Path.of(outputPath).toAbsolutePath();
        Files.createDirectories(path.getParent());
        return new FlatFileItemWriterBuilder<EtlRecord>()
                .name("etlWriter")
                .resource(new FileSystemResource(path))
                .headerCallback(writer -> writer.write("text"))
                .lineAggregator(item -> "\"" + item.text().replace("\"", "\"\"") + "\"")
                .build();
    }
}

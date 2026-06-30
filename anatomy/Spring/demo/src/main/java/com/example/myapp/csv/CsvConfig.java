package com.example.myapp.csv;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class CsvConfig {

    @Bean
    public PersonFileWatcher personFileWatcher(
            @Value("${app.csv.data-folder}") String dataDir,
            @Value("${app.csv.archive-folder}") String archiveDir) {
        return new PersonFileWatcher(dataDir, archiveDir);
    }

    @Bean
    public EmployeeFileWatcher employeeFileWatcher(
            @Value("${app.csv.employee.data-folder}") String dataDir,
            @Value("${app.csv.employee.archive-folder}") String archiveDir) {
        return new EmployeeFileWatcher(dataDir, archiveDir);
    }
}

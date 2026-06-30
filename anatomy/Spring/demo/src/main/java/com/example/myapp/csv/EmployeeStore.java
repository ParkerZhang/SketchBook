package com.example.myapp.csv;

import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;

@Service
public class EmployeeStore {

    private final Object lock = new Object();

    private final EmployeeFileWatcher employeeWatcher;
    private final ApplicationEventPublisher eventPublisher;

    private List<Employee> employees = List.of();

    public EmployeeStore(EmployeeFileWatcher employeeWatcher,
                         ApplicationEventPublisher eventPublisher) {
        this.employeeWatcher = employeeWatcher;
        this.eventPublisher = eventPublisher;
    }

    @PostConstruct
    public void loadOnStartup() {
        loadEmployees();
    }

    @Scheduled(fixedDelayString = "${app.csv.poll-interval:30000}")
    public void loadOnSchedule() {
        loadEmployees();
    }

    public List<Employee> loadEmployees() {
        synchronized (lock) {
            employees = employeeWatcher.processAll();
        }
        eventPublisher.publishEvent(new DataLoadedEvent(this));
        return employees;
    }

    public List<Employee> findAllEmployees() {
        return employees;
    }

    Object getLock() {
        return lock;
    }
}

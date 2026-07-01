package com.example.myapp.csv;

import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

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

    @PreDestroy
    public void onShutdown() {
        var count = loadEmployees().size();
        if (count > 0) {
            org.slf4j.LoggerFactory.getLogger(getClass()).info("Shutdown: processed {} remaining employees", count);
        }
    }

    public List<Employee> loadEmployees() {
        synchronized (lock) {
            employees = employeeWatcher.processAll();
        }
        eventPublisher.publishEvent(new DataLoadedEvent(this));
        return employees;
    }

    public Employee findById(int index) {
        synchronized (lock) {
            if (index < 0 || index >= employees.size()) {
                return null;
            }
            return employees.get(index);
        }
    }

    public List<Employee> findAllEmployees() {
        return employees;
    }

    Object getLock() {
        return lock;
    }
}

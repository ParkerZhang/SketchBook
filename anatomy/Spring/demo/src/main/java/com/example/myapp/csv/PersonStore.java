package com.example.myapp.csv;

import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

@Service
public class PersonStore {

    private final Object lock = new Object();

    private final PersonFileWatcher personWatcher;
    private final EmployeeStore employeeStore;
    private final ApplicationEventPublisher eventPublisher;

    private List<Person> people = List.of();

    public PersonStore(PersonFileWatcher personWatcher, EmployeeStore employeeStore,
                       ApplicationEventPublisher eventPublisher) {
        this.personWatcher = personWatcher;
        this.employeeStore = employeeStore;
        this.eventPublisher = eventPublisher;
    }

    @PostConstruct
    public void loadOnStartup() {
        loadPeople();
    }

    @Scheduled(fixedDelayString = "${app.csv.poll-interval:30000}")
    public void loadOnSchedule() {
        loadPeople();
    }

    @PreDestroy
    public void onShutdown() {
        var count = loadPeople().size();
        if (count > 0) {
            org.slf4j.LoggerFactory.getLogger(getClass()).info("Shutdown: processed {} remaining people", count);
        }
    }

    public List<Person> loadPeople() {
        synchronized (lock) {
            people = personWatcher.processAll();
        }
        eventPublisher.publishEvent(new DataLoadedEvent(this));
        return people;
    }

    public Person findById(int index) {
        synchronized (lock) {
            if (index < 0 || index >= people.size()) {
                return null;
            }
            return people.get(index);
        }
    }

    public List<Person> findAllPeople() {
        return people;
    }

    public List<Profile> buildProfiles() {
        synchronized (lock) {
            synchronized (employeeStore.getLock()) {
                return ProfileLoader.buildProfiles(people, employeeStore.findAllEmployees());
            }
        }
    }
}

package com.example.myapp.csv;

import java.util.List;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

@Service
public class ProfileService {

    private final PersonStore personStore;
    private final ApplicationEventPublisher eventPublisher;

    private List<Profile> profiles = List.of();

    public ProfileService(PersonStore personStore, ApplicationEventPublisher eventPublisher) {
        this.personStore = personStore;
        this.eventPublisher = eventPublisher;
    }

    @EventListener
    public void onDataLoaded(DataLoadedEvent event) {
        profiles = personStore.buildProfiles();
        eventPublisher.publishEvent(new ProfilesRebuiltEvent(this, profiles));
    }

    public List<Profile> findAll() {
        return profiles;
    }

    public List<Profile> rebuild() {
        onDataLoaded(new DataLoadedEvent(this));
        return profiles;
    }
}

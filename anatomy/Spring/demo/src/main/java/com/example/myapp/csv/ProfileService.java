package com.example.myapp.csv;

import java.time.Duration;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

@Service
public class ProfileService {

    private static final Logger log = LoggerFactory.getLogger(ProfileService.class);

    private final PersonStore personStore;
    private final ApplicationEventPublisher eventPublisher;
    private final Duration buildDelay;

    private List<Profile> profiles = List.of();

    public ProfileService(PersonStore personStore, ApplicationEventPublisher eventPublisher,
                          @Value("${app.csv.profile.build-delay:0}") Duration buildDelay) {
        this.personStore = personStore;
        this.eventPublisher = eventPublisher;
        this.buildDelay = buildDelay;
    }

    @EventListener
    public void onDataLoaded(DataLoadedEvent event) {
        profiles = personStore.buildProfiles();
        if (!buildDelay.isZero()) {
            log.info("Profile build complete ({} people, {} profiles), delaying {} before publishing event...",
                profiles.size(), profiles.size(), buildDelay);
            try {
                Thread.sleep(buildDelay.toMillis());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            log.info("Delay complete, publishing ProfilesRebuiltEvent");
        }
        eventPublisher.publishEvent(new ProfilesRebuiltEvent(this, profiles));
    }

    public Profile findById(int index) {
        if (index < 0 || index >= profiles.size()) {
            return null;
        }
        return profiles.get(index);
    }

    public List<Profile> findAll() {
        return profiles;
    }

    public List<Profile> rebuild() {
        onDataLoaded(new DataLoadedEvent(this));
        return profiles;
    }
}

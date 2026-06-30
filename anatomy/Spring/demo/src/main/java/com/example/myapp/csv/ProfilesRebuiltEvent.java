package com.example.myapp.csv;

import java.util.List;

import org.springframework.context.ApplicationEvent;

public class ProfilesRebuiltEvent extends ApplicationEvent {

    private final List<Profile> profiles;

    public ProfilesRebuiltEvent(Object source, List<Profile> profiles) {
        super(source);
        this.profiles = profiles;
    }

    public List<Profile> getProfiles() {
        return profiles;
    }
}

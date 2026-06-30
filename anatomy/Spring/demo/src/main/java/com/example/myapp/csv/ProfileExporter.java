package com.example.myapp.csv;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

@Service
public class ProfileExporter {

    private final Path outputDir;
    private final AtomicLong counter = new AtomicLong();

    public ProfileExporter(@Value("${app.csv.profile-output-dir:.}") String outputDir) {
        this.outputDir = Path.of(outputDir);
    }

    @EventListener
    public void onProfilesRebuilt(ProfilesRebuiltEvent event) {
        var filename = "profiles-" + timestamp() + "-" + counter.incrementAndGet() + ".csv";
        ProfileWriter.write(event.getProfiles(), outputDir.resolve(filename));
    }

    private static String timestamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS"));
    }
}

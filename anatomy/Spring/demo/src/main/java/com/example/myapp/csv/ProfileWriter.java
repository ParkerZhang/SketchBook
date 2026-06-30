package com.example.myapp.csv;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

public class ProfileWriter {

    private static final String HEADER = "Name,Age,City,Occupation";

    public static void write(List<Profile> profiles, Path output) {
        try {
            Files.writeString(output, writeToString(profiles));
        } catch (IOException e) {
            throw new RuntimeException("Failed to write profiles to " + output, e);
        }
    }

    public static String writeToString(List<Profile> profiles) {
        var lines = profiles.stream()
            .map(ProfileWriter::toLine)
            .collect(Collectors.toList());
        lines.add(0, HEADER);
        return String.join("\n", lines);
    }

    private static String toLine(Profile p) {
        return p.getName() + ","
            + p.getAge() + ","
            + nullable(p.getCity()) + ","
            + nullable(p.getOccupation());
    }

    private static String nullable(String value) {
        return value != null ? value : "";
    }
}

package com.example.myapp.csv;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class ProfileLoader {

    public static List<Profile> buildProfiles(List<Person> people, List<Employee> employees) {
        var byName = new HashMap<String, Employee>();
        for (var e : employees) {
            byName.put(e.getName(), e);
        }

        var profiles = new ArrayList<Profile>();
        for (var p : people) {
            var profile = new Profile();
            profile.setName(p.getName());
            profile.setAge(p.getAge());
            var emp = byName.get(p.getName());
            if (emp != null) {
                profile.setCity(emp.getCity());
                profile.setOccupation(emp.getOccupation());
            }
            profiles.add(profile);
        }
        return profiles;
    }
}

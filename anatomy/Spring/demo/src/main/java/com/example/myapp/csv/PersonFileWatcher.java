package com.example.myapp.csv;

public class PersonFileWatcher extends CsvFileWatcher<Person> {

    public PersonFileWatcher(String dataDir, String archiveDir) {
        super(dataDir, archiveDir);
    }

    @Override
    protected Class<Person> getType() {
        return Person.class;
    }
}

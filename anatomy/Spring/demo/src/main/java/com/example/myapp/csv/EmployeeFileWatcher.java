package com.example.myapp.csv;

public class EmployeeFileWatcher extends CsvFileWatcher<Employee> {

    public EmployeeFileWatcher(String dataDir, String archiveDir) {
        super(dataDir, archiveDir);
    }

    @Override
    protected Class<Employee> getType() {
        return Employee.class;
    }
}

package com.example.myapp.csv;

import org.springframework.context.ApplicationEvent;

public class DataLoadedEvent extends ApplicationEvent {

    public DataLoadedEvent(Object source) {
        super(source);
    }
}

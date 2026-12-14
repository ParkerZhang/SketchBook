package com.interview.etl.demo;

import com.interview.etl.Loader;

import java.util.List;

public final class ConsoleLoader implements Loader<String> {

    @Override
    public void load(String item) {
        System.out.println(item);
    }

    @Override
    public void loadBatch(List<String> batch) {
        System.out.println(batch);
    }
}

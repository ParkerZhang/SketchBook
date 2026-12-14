package com.interview.etl.demo;

import com.interview.etl.EtlPipeline;
import com.interview.etl.Transformer;

import java.util.List;
import java.util.Locale;

public final class EtlDemo {

    private EtlDemo() {
    }

    public static void main(String[] args) throws Exception {
        var extractor = new ListExtractor<>(List.of("first record", "second record"));
        Transformer<String, String> transformer = input -> input.toUpperCase(Locale.SIMPLIFIED_CHINESE);
        var loader = new ConsoleLoader();

        new EtlPipeline<>(extractor, transformer, loader, 2).run();
    }
}

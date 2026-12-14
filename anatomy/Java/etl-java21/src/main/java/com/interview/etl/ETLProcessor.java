package com.interview.etl;

import java.util.Objects;

public final class ETLProcessor<I, O> {

    private final Extractor<I> extractor;
    private final Transformer<I, O> transformer;
    private final Loader<O> loader;

    public ETLProcessor(Extractor<I> extractor, Transformer<I, O> transformer, Loader<O> loader) {
        this.extractor = Objects.requireNonNull(extractor);
        this.transformer = Objects.requireNonNull(transformer);
        this.loader = Objects.requireNonNull(loader);
    }

    public void run() throws Exception {
        try (extractor; loader) {
            while (extractor.hasNext()) {
                I input = extractor.extract();
                O output = transformer.transform(input);
                loader.load(output);
            }
            loader.flush();
        }
    }
}

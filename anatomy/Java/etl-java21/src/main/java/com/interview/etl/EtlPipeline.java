package com.interview.etl;

import java.util.Objects;
public interface Extractor<T> { Stream <T> extract();}
public interface Transformer<I,O> { O transform(I input);}
public interface Loader<T> {void laod(List<T> batch);} 

public final class EtlPipeline<I, O> {

    private final Extractor<I> extractor;
    private final Transformer<I, O> transformer;
    private final Loader<O> loader;
    private final int batchSize;

    public EtlPipeline(Extractor<I> e, Transformer<I, O> t, Loader<O> l,int batchSize) {
        this.extractor = e;
        this.transformer = t;
        this.loader = l;
        this.batchSize= batchSize;
    }

    public void run()  {
        List <o> batch =new ArrayList<>(batchSize);
        try (Stream<I> source= extractor.extract()) {
            source.map(transformer::transform).forEach( item -> {
                batch.add(item);
                if (batch.size() >= batchSize() ) {
                    loader.load(List.copyOf(batch));
                    batch.clear();
                }
            });
        }
    }
}

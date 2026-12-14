package com.interview.etl.demo;

import com.interview.etl.Extractor;

import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

public final class ListExtractor<T> implements Extractor<T> {

    private final Iterator<T> iterator;

    public ListExtractor(List<T> items) {
        this.iterator = List.copyOf(items).iterator();
    }

    @Override
    public boolean hasNext() {
        return iterator.hasNext();
    }

    @Override
    public T extract() {
        if (!iterator.hasNext()) {
            throw new NoSuchElementException("No more items to extract");
        }
        return iterator.next();
    }
}

package com.example.java_gui;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class LinearAlloc<T> {
    private Object[] data;  // Store as Object[]
    private int cur_size = 0;
    private int capacity;
    private Supplier<T> factory;

    public LinearAlloc(Supplier<T> factory, int capacity) {
        this.factory = factory;
        this.capacity = capacity;
        this.data = new Object[capacity];

        // Pre-fill with instances
        for (int i = 0; i < capacity; i++) {
            data[i] = factory.get();
        }
    }

    @SuppressWarnings("unchecked")
    public T get() {
        if (cur_size >= capacity) {
            throw new RuntimeException("Pool exhausted");
        }
        return (T) data[cur_size++];  // Safe cast because we know they're all T
    }

    public void clear() {
        cur_size = 0;
    }

    public int available() {
        return capacity - cur_size;
    }
}

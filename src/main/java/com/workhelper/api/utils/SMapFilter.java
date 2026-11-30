package com.workhelper.api.utils;

import com.workhelper.api.model.SMap;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

// 반드시 참조용으로만 사용할것 (외부에서 원본 객체의 수정x)
public class SMapFilter {

    private final List<SMap<String, Object>> list;
    private final List<Predicate<SMap<String, Object>>> predicates = new ArrayList<>();

    private SMapFilter(List<SMap<String, Object>> list) {
        this.list = Optional.ofNullable(list)
                .map(ArrayList::new)   // shallow copy
                .orElseGet(ArrayList::new);
    }

    public static SMapFilter of(List<SMap<String, Object>> list) {
        return new SMapFilter(list);
    }

    public SMapFilter notNull(String key) {
        predicates.add(row -> row.containsKey(key) && row.get(key) != null);
        return this;
    }

    public SMapFilter isNull(String key) {
        predicates.add(row -> !row.containsKey(key) || row.get(key) == null);
        return this;
    }

    public SMapFilter eq(String key, String value) {
        predicates.add(row ->
                Objects.equals(row.getString(key), value)
        );
        return this;
    }

    // not equals
    public SMapFilter ne(String key, Object value) {
        predicates.add(row ->
                !Objects.equals(row.get(key), value)
        );
        return this;
    }

    // contains
    public SMapFilter contains(String key, String value) {
        predicates.add(row -> {
            String rowVal = row.getString(key);

            if (rowVal == null || value == null) {
                return false;
            }

            return rowVal.contains(value);
        });

        return this;
    }

    // startsWith
    public SMapFilter startsWith(String key, String value) {
        predicates.add(row -> {
            String rowVal = row.getString(key);

            if (rowVal == null || value == null) {
                return false;
            }

            return rowVal.startsWith(value);
        });

        return this;
    }

    // endsWith
    public SMapFilter endsWith(String key, String value) {
        predicates.add(row -> {
            String rowVal = row.getString(key);

            if (rowVal == null || value == null) {
                return false;
            }

            return rowVal.endsWith(value);
        });

        return this;
    }


    public List<SMap<String, Object>> toList() {
        return list.stream()
                .filter(this::matches)
                .collect(Collectors.toList())
                ;
    }

    public SMap<String, Object> findFirst() {
        return list.stream()
                .filter(this::matches)
                .findFirst()
                .orElse(null);
    }

    private boolean matches(SMap<String, Object> row) {
        for (Predicate<SMap<String, Object>> predicate : predicates) {
            if (!predicate.test(row)) {
                return false;
            }
        }
        return true;
    }
}
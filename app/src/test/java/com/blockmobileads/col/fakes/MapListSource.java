package com.blockmobileads.col.fakes;

import com.blockmobileads.col.domain.port.BuiltInListSource;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MapListSource implements BuiltInListSource {
    private final Map<String, List<String>> lists = new HashMap<>();

    public MapListSource with(String name, String... lines) {
        lists.put(name, Arrays.asList(lines));
        return this;
    }

    @Override
    public List<String> lines(String listName) {
        return lists.getOrDefault(listName, Collections.emptyList());
    }
}

package com.blockmobileads.col.domain.port;

import java.util.List;

/** Listas de dominios que viajan dentro del APK. */
public interface BuiltInListSource {
    List<String> lines(String listName);
}

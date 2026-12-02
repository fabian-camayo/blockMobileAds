package com.blockmobileads.col.adapter;

import android.content.Context;
import android.content.res.AssetManager;

import com.blockmobileads.col.domain.port.BuiltInListSource;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Listas incluidas en {@code assets/blocklists/<nombre>.txt}. */
public final class AssetListSource implements BuiltInListSource {
    private final AssetManager assets;

    public AssetListSource(Context context) {
        this.assets = context.getApplicationContext().getAssets();
    }

    @Override
    public List<String> lines(String listName) {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                assets.open("blocklists/" + listName + ".txt"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) lines.add(line);
        } catch (IOException e) {
            // Las listas viajan en el APK: si falta una, el APK está mal empaquetado.
            throw new UncheckedIOException("Lista incluida ausente: " + listName, e);
        }
        return lines;
    }
}

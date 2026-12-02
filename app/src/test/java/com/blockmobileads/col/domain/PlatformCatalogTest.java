package com.blockmobileads.col.domain;

import com.blockmobileads.col.domain.model.Platform;
import com.blockmobileads.col.domain.rules.HostsParser;
import com.blockmobileads.col.domain.rules.PlatformCatalog;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** Comprueba que los recursos empaquetados cuadran con el catálogo del dominio. Gradle ejecuta los tests desde app/. */
public final class PlatformCatalogTest {

    @Test
    public void packagesMapToPlatforms() {
        assertEquals(Platform.YOUTUBE, PlatformCatalog.platformForPackage("com.google.android.youtube"));
        assertEquals(Platform.TIKTOK, PlatformCatalog.platformForPackage("com.ss.android.ugc.trill"));
        assertNull(PlatformCatalog.platformForPackage("com.whatsapp"));
        assertNull(PlatformCatalog.platformForPackage(null));
    }

    @Test
    public void accessibilityConfigListsExactlyTheCatalogPackages() throws IOException {
        String xml = new String(Files.readAllBytes(Paths.get("src/main/res/xml/accessibility_service_config.xml")), StandardCharsets.UTF_8);
        Matcher m = Pattern.compile("android:packageNames=\"([^\"]+)\"").matcher(xml);
        assertTrue(m.find());
        Set<String> declared = new HashSet<>(Arrays.asList(m.group(1).split(",")));
        assertEquals(PlatformCatalog.targetPackages(), declared);
    }

    @Test
    public void everyBuiltInListExistsAndEveryLineParses() throws IOException {
        for (Platform p : Platform.values()) {
            Path file = Paths.get("src/main/assets/blocklists", PlatformCatalog.listName(p) + ".txt");
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            int domains = 0;
            for (String line : lines) {
                if (!HostsParser.isContent(line)) continue;
                assertFalse(file + ": " + line, HostsParser.parseLine(line).isEmpty());
                domains++;
            }
            assertTrue(file + " vacía", domains > 0);
        }
    }
}

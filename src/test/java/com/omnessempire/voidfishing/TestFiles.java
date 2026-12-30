package com.omnessempire.voidfishing;

import com.omnessempire.voidfishing.core.Balance;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.bukkit.configuration.file.YamlConfiguration;

/** Loads the files that ship inside the JAR. */
public final class TestFiles {
    private TestFiles() {}

    public static YamlConfiguration yaml(String name) {
        return YamlConfiguration.loadConfiguration(new InputStreamReader(TestFiles.class.getResourceAsStream("/" + name), StandardCharsets.UTF_8));
    }

    public static Balance balance() {
        return new Balance(yaml("balance.yml"));
    }
}

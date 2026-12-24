package com.minephone.client;

import net.minecraftforge.fml.loading.FMLPaths;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class PhoneData {
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("minephone.properties");
    private static final Properties P = new Properties();
    public static final List<String> inbox = new ArrayList<>();

    public static String get(String key, String def) { return P.getProperty(key, def); }

    public static void set(String key, String value) {
        P.setProperty(key, value);
        try (Writer w = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) { P.store(w, "MineOS"); }
        catch (IOException e) { System.err.println("MinePhone: no se pudo guardar " + e); }
    }

    public static void load() {
        if (!Files.exists(FILE)) return;
        try (Reader r = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) { P.load(r); }
        catch (IOException e) { System.err.println("MinePhone: no se pudo leer " + e); }
    }
}

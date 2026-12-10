package com.unseensmp.donations;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

/** Loaded from config/unseen-donations.json (created on first start). */
public final class Config {
    public double basic = 1_000;       // basic animation
    public double crazy = 10_000;      // CRAZY animation
    public double nuke = 100_000;      // single nuke
    public double raid = 1_000_000;    // nuke raid

    /** "spawn" = play at world spawn, "donor" = play at the donor's position if they are online. */
    public String location = "spawn";
    public int raidNukes = 10;
    public int raidRadius = 45;

    private static Config instance = new Config();

    public static Config get() {
        return instance;
    }

    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("unseen-donations.json");
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try {
            if (Files.exists(path)) {
                try (Reader r = Files.newBufferedReader(path)) {
                    Config loaded = gson.fromJson(r, Config.class);
                    if (loaded != null) instance = loaded;
                }
            }
            Files.writeString(path, gson.toJson(instance));
        } catch (Exception e) {
            UnseenDonations.LOG.error("Could not read/write config, using defaults", e);
        }
    }
}

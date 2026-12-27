package dev.myutils;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    public boolean info = true;
    public boolean armor = true;
    public boolean armorWarning = true;
    public boolean fullBright = false;
    public boolean zoom = true;
    public boolean elytraSwap = true;
    public boolean middleClick = true;
    public boolean safeMode = false;
    public int infoX = 4, infoY = 4, armorX = 4, armorY = 46;

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("myutils.json");

    static Config load() {
        try {
            Config c = new Gson().fromJson(Files.readString(FILE), Config.class);
            return c != null ? c : new Config();
        } catch (Exception e) {
            return new Config();
        }
    }

    void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(this));
        } catch (Exception e) {
            System.err.println("MyUtils: config not saved: " + e);
        }
    }
}

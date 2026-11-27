package com.champions;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

/** Arquivo config/champions.json (criado automaticamente na primeira execucao). */
public class Config {
    public int intervalSeconds = 600;      // renovacao da vitrine
    public int startVp = 3000;             // VP inicial
    public int rewardVp = 150;             // recompensa do pedestal
    public int rewardCooldownSeconds = 300;
    public int rerollCost = 100;           // custo de "Trocar vitrine"
    public int level = 50;                 // nivel dos Pokemon recrutados
    public int minPerfectIvs = 6;          // 0 = IVs aleatorios
    public boolean excludeGen9 = false;    // true se sua versao do Cobblemon nao tem Gen 9/Hisui

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static Config load() {
        Path p = FabricLoader.getInstance().getConfigDir().resolve("champions.json");
        try {
            if (Files.exists(p)) {
                try (Reader r = Files.newBufferedReader(p)) {
                    Config c = GSON.fromJson(r, Config.class);
                    if (c != null) return c;
                }
            }
            Config c = new Config();
            Files.writeString(p, GSON.toJson(c));
            return c;
        } catch (Exception e) {
            ChampionsMod.LOG.error("Erro lendo config", e);
            return new Config();
        }
    }
}

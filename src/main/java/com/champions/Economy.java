package com.champions;

import com.google.gson.Gson;
import net.minecraft.ChatFormatting;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Saldo de VP por jogador, salvo em <mundo>/champions_vp.json. */
public class Economy {
    static class Data {
        Map<String, Integer> vp = new HashMap<>();
        Set<String> seen = new HashSet<>();
    }

    private final Gson gson = new Gson();
    private final Path file;
    private Data data = new Data();
    private boolean dirty = false;
    final Map<UUID, Long> rewardReadyAt = new HashMap<>();

    Economy(MinecraftServer server) {
        file = server.getWorldPath(LevelResource.ROOT).resolve("champions_vp.json");
        try {
            if (Files.exists(file)) {
                try (Reader r = Files.newBufferedReader(file)) {
                    Data d = gson.fromJson(r, Data.class);
                    if (d != null) data = d;
                }
            }
        } catch (Exception e) {
            ChampionsMod.LOG.error("Erro lendo champions_vp.json", e);
        }
    }

    public int get(UUID u) { return data.vp.getOrDefault(u.toString(), 0); }

    /** Ponto de integracao para o futuro mod de ranked: Economy.add(uuid, pontos). */
    public void add(UUID u, int n) { data.vp.merge(u.toString(), n, Integer::sum); dirty = true; }

    public void set(UUID u, int n) { data.vp.put(u.toString(), n); dirty = true; }

    public boolean spend(UUID u, int n) {
        if (get(u) < n) return false;
        add(u, -n);
        return true;
    }

    void welcome(ServerPlayer p) {
        if (data.seen.add(p.getUUID().toString())) {
            add(p.getUUID(), ChampionsMod.cfg.startVp);
            Util.msg(p, "★ Bem-vindo ao Champions! Você recebeu " + ChampionsMod.cfg.startVp + " VP. Use /vp para ver seu saldo.", ChatFormatting.GOLD);
        }
    }

    void save() {
        if (!dirty) return;
        try {
            Files.writeString(file, gson.toJson(data));
            dirty = false;
        } catch (Exception e) {
            ChampionsMod.LOG.error("Erro salvando champions_vp.json", e);
        }
    }
}

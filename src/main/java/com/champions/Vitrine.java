package com.champions;

import com.google.gson.Gson;
import net.minecraft.server.MinecraftServer;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Vitrine de recrutamento: 36 pedestais com Pokemon aleatorios em forma final. */
public class Vitrine {
    public static class Mon {
        public String species;
        public String name;
        public String ball;
        public int cost;
        public int gen;
    }

    public static final int SLOTS = 36;
    public final List<Mon> pool = new ArrayList<>();
    public final Mon[] slots = new Mon[SLOTS];
    private final Random rnd = new Random();
    private int secondsLeft;

    Vitrine() { loadPool(); }

    void loadPool() {
        pool.clear();
        try {
            Path p = Util.configFile("champions_pool.json", "/champions_defaults/pool.json");
            try (Reader r = Files.newBufferedReader(p)) {
                Mon[] arr = new Gson().fromJson(r, Mon[].class);
                for (Mon m : arr) {
                    if (ChampionsMod.cfg.excludeGen9 && m.gen == 9) continue;
                    pool.add(m);
                }
            }
        } catch (Exception e) {
            ChampionsMod.LOG.error("Erro lendo champions_pool.json", e);
        }
    }

    /** Sorteia todos os slots sem repeticao. */
    void rotate(MinecraftServer s) {
        List<Mon> c = new ArrayList<>(pool);
        Collections.shuffle(c, rnd);
        for (int i = 0; i < SLOTS; i++) slots[i] = i < c.size() ? c.get(i) : null;
        secondsLeft = ChampionsMod.cfg.intervalSeconds;
        refresh(s);
    }

    /** Sorteia so um slot (apos uma compra), evitando espécies ja expostas. */
    void rerollSlot(MinecraftServer s, int n) {
        List<Mon> c = new ArrayList<>();
        for (Mon m : pool) {
            boolean used = false;
            for (Mon x : slots) if (x != null && x.species.equals(m.species)) { used = true; break; }
            if (!used) c.add(m);
        }
        slots[n - 1] = c.isEmpty() ? null : c.get(rnd.nextInt(c.size()));
        refreshSlot(s, n);
    }

    void tickSecond(MinecraftServer s) {
        secondsLeft--;
        if (secondsLeft <= 0) { rotate(s); return; }
        updateTimer(s);
        if (secondsLeft % 5 == 0) refresh(s);   // re-sincroniza pedestais que acabaram de carregar
    }

    void refresh(MinecraftServer s) {
        for (int n = 1; n <= SLOTS; n++) refreshSlot(s, n);
        updateTimer(s);
    }

    void refreshSlot(MinecraftServer s, int n) {
        Mon m = slots[n - 1];
        String name = m == null ? "—" : m.name;
        int cost = m == null ? 0 : m.cost;
        String ball = m == null ? "poke_ball" : m.ball;
        String txt = "[{\"text\":\"" + name + "\",\"color\":\"gold\",\"bold\":true},"
                + "{\"text\":\"\\\\nNv." + ChampionsMod.cfg.level + " · " + cost + " VP\",\"color\":\"green\"}]";
        Util.quiet(s, "data modify entity @e[type=minecraft:text_display,tag=slot_txt_" + n + ",limit=1] text set value '" + txt + "'");
        Util.quiet(s, "data modify entity @e[type=minecraft:item_display,tag=slot_itm_" + n + ",limit=1] item.id set value \"cobblemon:" + ball + "\"");
    }

    void updateTimer(MinecraftServer s) {
        int mm = secondsLeft / 60, ss = secondsLeft % 60;
        String t = String.format("%d:%02d", mm, ss);
        String txt = "[{\"text\":\"Nova vitrine em \",\"color\":\"gray\"},{\"text\":\"" + t + "\",\"color\":\"yellow\"}]";
        Util.quiet(s, "data modify entity @e[type=minecraft:text_display,tag=rot_timer,limit=1] text set value '" + txt + "'");
    }
}

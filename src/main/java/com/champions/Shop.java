package com.champions;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraft.ChatFormatting;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Compras e estacoes. As entradas vem de config/champions_shop.json (chave = tag do pedestal). */
public class Shop {
    public static class Entry {
        public String type;   // item | edit | heal | reward | reroll
        public String item;
        public String props;
        public String label;
        public int count = 1;
        public int cost;
        public int slot;
    }

    public Map<String, Entry> entries = new HashMap<>();

    void load() {
        try {
            Path p = Util.configFile("champions_shop.json", "/champions_defaults/shop.json");
            Type t = new TypeToken<Map<String, Entry>>() { }.getType();
            try (Reader r = Files.newBufferedReader(p)) {
                Map<String, Entry> m = new Gson().fromJson(r, t);
                if (m != null) entries = m;
            }
        } catch (Exception e) {
            ChampionsMod.LOG.error("Erro lendo champions_shop.json", e);
        }
    }

    private static void ding(ServerPlayer p) {
        p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.2f);
    }

    private static boolean lacksVp(ServerPlayer p, int cost, String what) {
        if (ChampionsMod.eco.get(p.getUUID()) >= cost) return false;
        Util.msg(p, "✖ VP insuficiente para " + what + " (" + cost + " VP).", ChatFormatting.RED);
        return true;
    }

    private static void charged(ServerPlayer p, int cost, String text) {
        ChampionsMod.eco.spend(p.getUUID(), cost);
        Util.msg(p, text + (cost > 0 ? " · -" + cost + " VP" : ""), ChatFormatting.GREEN);
        Util.bar(p, "Saldo: " + ChampionsMod.eco.get(p.getUUID()) + " VP");
        ding(p);
    }

    void buySlot(MinecraftServer s, ServerPlayer p, int n) {
        if (n < 1 || n > Vitrine.SLOTS) return;
        Vitrine.Mon m = ChampionsMod.vitrine.slots[n - 1];
        if (m == null) { Util.msg(p, "✖ Pedestal vazio.", ChatFormatting.RED); return; }
        if (lacksVp(p, m.cost, m.name)) return;
        Config c = ChampionsMod.cfg;
        String cmd = "givepokemonother " + p.getScoreboardName() + " " + m.species + " level=" + c.level
                + (c.minPerfectIvs > 0 ? " min_perfect_ivs=" + c.minPerfectIvs : "");
        if (Util.ok(s, s.createCommandSourceStack().withSuppressedOutput(), cmd)) {
            charged(p, m.cost, "✔ Recrutado: " + m.name + " (Nv." + c.level + ")");
            ChampionsMod.vitrine.rerollSlot(s, n);
        } else {
            Util.msg(p, "✖ Não foi possível recrutar " + m.name + " (espécie indisponível nesta versão?).", ChatFormatting.RED);
        }
    }

    void handle(MinecraftServer s, ServerPlayer p, Entry e) {
        String label = e.label == null ? e.type : e.label;
        switch (e.type) {
            case "item" -> {
                if (lacksVp(p, e.cost, label)) return;
                String cmd = "give " + p.getScoreboardName() + " " + e.item + " " + e.count;
                if (Util.ok(s, s.createCommandSourceStack().withSuppressedOutput(), cmd)) charged(p, e.cost, "✔ Comprado: " + label);
                else Util.msg(p, "✖ Item indisponível (confira o ID do item/mod).", ChatFormatting.RED);
            }
            case "edit" -> {
                if (lacksVp(p, e.cost, label)) return;
                String cmd = "pokemonedit " + e.slot + " " + e.props;
                if (Util.ok(s, p.createCommandSourceStack().withPermission(4).withSuppressedOutput(), cmd)) charged(p, e.cost, "✔ Aplicado: " + label);
                else Util.msg(p, "✖ Falhou. Há um Pokémon no slot " + e.slot + " da sua equipe?", ChatFormatting.RED);
            }
            case "heal" -> {
                if (Util.ok(s, p.createCommandSourceStack().withPermission(4).withSuppressedOutput(), "healpokemon")) {
                    Util.msg(p, "✔ Sua equipe foi curada!", ChatFormatting.GREEN);
                    ding(p);
                } else Util.msg(p, "✖ Não foi possível curar agora (em batalha?).", ChatFormatting.RED);
            }
            case "reward" -> {
                long now = System.currentTimeMillis();
                long ready = ChampionsMod.eco.rewardReadyAt.getOrDefault(p.getUUID(), 0L);
                if (now < ready) {
                    Util.msg(p, "⏳ Próxima recompensa em " + ((ready - now) / 1000 + 1) + " s.", ChatFormatting.YELLOW);
                    return;
                }
                ChampionsMod.eco.add(p.getUUID(), ChampionsMod.cfg.rewardVp);
                ChampionsMod.eco.rewardReadyAt.put(p.getUUID(), now + ChampionsMod.cfg.rewardCooldownSeconds * 1000L);
                Util.msg(p, "✔ +" + ChampionsMod.cfg.rewardVp + " VP!", ChatFormatting.GREEN);
                Util.bar(p, "Saldo: " + ChampionsMod.eco.get(p.getUUID()) + " VP");
                ding(p);
            }
            case "reroll" -> {
                int cost = ChampionsMod.cfg.rerollCost;
                if (lacksVp(p, cost, "trocar a vitrine")) return;
                charged(p, cost, "↻ Vitrine renovada!");
                ChampionsMod.vitrine.rotate(s);
            }
            default -> Util.msg(p, "Entrada desconhecida: " + e.type, ChatFormatting.RED);
        }
    }
}

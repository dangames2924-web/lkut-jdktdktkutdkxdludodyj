package com.champions;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

final class Util {
    private Util() { }

    /** Executa um comando; true se nao lancou erro. */
    static boolean ok(MinecraftServer s, CommandSourceStack src, String cmd) {
        try {
            s.getCommands().getDispatcher().execute(cmd, src);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static boolean quiet(MinecraftServer s, String cmd) {
        return ok(s, s.createCommandSourceStack().withSuppressedOutput(), cmd);
    }

    static void msg(ServerPlayer p, String text, ChatFormatting color) {
        p.displayClientMessage(Component.literal(text).withStyle(color), false);
    }

    static void bar(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text).withStyle(ChatFormatting.GOLD), true);
    }

    /** Copia o arquivo padrao para config/ se ainda nao existir e devolve o caminho. */
    static Path configFile(String name, String resource) throws IOException {
        Path p = FabricLoader.getInstance().getConfigDir().resolve(name);
        if (!Files.exists(p)) {
            try (InputStream in = ChampionsMod.class.getResourceAsStream(resource)) {
                if (in == null) throw new IOException("Recurso nao encontrado: " + resource);
                Files.copy(in, p);
            }
        }
        return p;
    }
}

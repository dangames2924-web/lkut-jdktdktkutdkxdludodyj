package com.champions;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ChampionsMod implements ModInitializer {
    public static final String ID = "champions";
    public static final Logger LOG = LoggerFactory.getLogger(ID);

    public static Config cfg = new Config();
    public static Economy eco;
    public static Vitrine vitrine;
    public static Shop shop;
    private static int ticks = 0;

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            cfg = Config.load();
            eco = new Economy(server);
            shop = new Shop();
            shop.load();
            vitrine = new Vitrine();
            vitrine.rotate(server);
            LOG.info("Champions Hub carregado: {} especies no pool.", vitrine.pool.size());
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> { if (eco != null) eco.save(); });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (eco != null) eco.welcome(handler.getPlayer());
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ticks++;
            if (vitrine == null) return;
            if (ticks % 20 == 0) vitrine.tickSecond(server);
            if (ticks % 1200 == 0) eco.save();
        });
        UseEntityCallback.EVENT.register(ChampionsMod::onUse);
        registerCommands();
    }

    private static InteractionResult onUse(Player p, Level w, InteractionHand hand, Entity e, EntityHitResult hit) {
        if (e.getType() != EntityType.INTERACTION || !e.getTags().contains("champ_btn")) return InteractionResult.PASS;
        if (w.isClientSide() || hand != InteractionHand.MAIN_HAND || !(p instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        MinecraftServer s = sp.getServer();
        if (s == null || shop == null) return InteractionResult.SUCCESS;
        for (String t : e.getTags()) {
            if (t.startsWith("slot_")) {
                try { shop.buySlot(s, sp, Integer.parseInt(t.substring(5))); } catch (NumberFormatException ignored) { }
                return InteractionResult.SUCCESS;
            }
            Shop.Entry en = shop.entries.get(t);
            if (en != null) { shop.handle(s, sp, en); return InteractionResult.SUCCESS; }
        }
        return InteractionResult.SUCCESS;
    }

    private static void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> {
            dispatcher.register(Commands.literal("vp")
                .executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    Util.msg(p, "Seu saldo: " + eco.get(p.getUUID()) + " VP", ChatFormatting.GOLD);
                    return 1;
                })
                .then(Commands.literal("add").requires(s -> s.hasPermission(2))
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("amount", IntegerArgumentType.integer())
                            .executes(c -> {
                                ServerPlayer t = EntityArgument.getPlayer(c, "player");
                                eco.add(t.getUUID(), IntegerArgumentType.getInteger(c, "amount"));
                                Util.msg(t, "Seu saldo: " + eco.get(t.getUUID()) + " VP", ChatFormatting.GOLD);
                                return 1;
                            }))))
                .then(Commands.literal("set").requires(s -> s.hasPermission(2))
                    .then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                            .executes(c -> {
                                ServerPlayer t = EntityArgument.getPlayer(c, "player");
                                eco.set(t.getUUID(), IntegerArgumentType.getInteger(c, "amount"));
                                Util.msg(t, "Seu saldo: " + eco.get(t.getUUID()) + " VP", ChatFormatting.GOLD);
                                return 1;
                            })))));

            dispatcher.register(Commands.literal("champions").requires(s -> s.hasPermission(2))
                .then(Commands.literal("rotate").executes(c -> {
                    vitrine.rotate(c.getSource().getServer());
                    return 1;
                }))
                .then(Commands.literal("reload").executes(c -> {
                    cfg = Config.load();
                    shop.load();
                    vitrine.loadPool();
                    vitrine.rotate(c.getSource().getServer());
                    return 1;
                })));
        });
    }
}

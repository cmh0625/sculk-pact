package dev.sculkpact.command;

import dev.sculkpact.SculkPact;
import dev.sculkpact.SculkPactConfig;
import dev.sculkpact.entity.EchoTrader;
import dev.sculkpact.punish.AlertStateMachine;
import dev.sculkpact.registry.ModEntities;
import dev.sculkpact.trade.TradeTable;
import dev.sculkpact.trade.TradeTableLoader;
import dev.sculkpact.vibration.TradeWeights;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * {@code /sculkpact} 命令：summon [玩家] 生成 echo_trader；reload 重载配置与数据表。
 * 权限等级 2（与 /reload 同级）。
 */
public final class SculkPactCommands {
    private SculkPactCommands() {
    }

    /** 注册命令（在 onInitialize 调用）。 */
    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                register(dispatcher));
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("sculkpact")
                .requires(source -> source.hasPermission(2));

        root.then(Commands.literal("summon")
                .executes(context -> summon(context.getSource(), null))
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(context -> summonAtPlayer(context.getSource(),
                                EntityArgument.getPlayer(context, "player")))));

        root.then(Commands.literal("reload")
                .executes(context -> reload(context.getSource())));

        root.then(Commands.literal("debug")
                .then(Commands.literal("on")
                        .executes(context -> debugOn(context.getSource())))
                .then(Commands.literal("off")
                        .executes(context -> debugOff(context.getSource())))
                .executes(context -> debugStatus(context.getSource())));

        root.then(Commands.literal("traders")
                .executes(context -> listTraders(context.getSource())));

        dispatcher.register(root);
    }

    private static int summonAtPlayer(CommandSourceStack source, ServerPlayer target) {
        return summon(source, target);
    }

    private static int summon(CommandSourceStack source, ServerPlayer target) {
        ServerLevel level = target != null ? target.serverLevel() : source.getLevel();
        Vec3 pos = target != null ? target.position() : source.getPosition();
        EchoTrader trader;
        try {
            trader = ModEntities.ECHO_TRADER.create(level);
        } catch (Exception e) {
            trader = null;
        }
        if (trader == null) {
            source.sendFailure(Component.translatable("command.sculkpact.summon.failure"));
            return 0;
        }
        trader.setPersistenceRequired();
        trader.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        level.addFreshEntity(trader);
        SculkPact.LOGGER.info("Summoned echo_trader at {} in {}", pos, level.dimension());
        source.sendSuccess(() -> Component.translatable("command.sculkpact.summon.success",
                String.format("%.1f", pos.x), String.format("%.1f", pos.y), String.format("%.1f", pos.z)), true);
        return 1;
    }

    private static int reload(CommandSourceStack source) {
        SculkPactConfig.reload();
        MinecraftServer server = source.getServer();
        TradeWeights.reloadNow(server.getResourceManager());
        TradeTableLoader.reloadNow(server.getResourceManager());
        int trades = TradeTable.get().getEntries().size();
        int weights = TradeWeights.all().size();
        source.sendSuccess(() -> Component.translatable("command.sculkpact.reload.success", trades, weights), true);
        return 1;
    }

    // ---- debug / traders ----

    private static int debugOn(CommandSourceStack source) {
        SculkPactConfig cfg = SculkPactConfig.get();
        cfg = new SculkPactConfig(
                cfg.radius(), cfg.maxGainPerTick(), cfg.sameTypeStacking(),
                cfg.alertDecayPerTick(), cfg.logUnknownEvents(),
                true, cfg.debugLogVibration(),
                cfg.thresholdLow(), cfg.thresholdMid(), cfg.thresholdHigh(),
                cfg.tierLowEnabled(), cfg.tierLowIntensity(),
                cfg.tierMidEnabled(), cfg.tierMidIntensity(),
                cfg.tierHighEnabled(), cfg.tierHighIntensity(),
                cfg.punishEnabled(), cfg.wardenEnabled(), cfg.resetOnPunish(),
                cfg.sonicBoomDamage(), cfg.shriekRadius(), cfg.wardenDistance(),
                cfg.darknessDuration(), cfg.slownessDuration(), cfg.slownessAmplifier());
        SculkPactConfig.setForDebug(cfg);
        source.sendSuccess(() -> Component.translatable("command.sculkpact.debug.on"), true);
        SculkPact.LOGGER.info("[sculkpact] debug ON");
        return 1;
    }

    private static int debugOff(CommandSourceStack source) {
        SculkPactConfig cfg = SculkPactConfig.get();
        cfg = new SculkPactConfig(
                cfg.radius(), cfg.maxGainPerTick(), cfg.sameTypeStacking(),
                cfg.alertDecayPerTick(), cfg.logUnknownEvents(),
                false, cfg.debugLogVibration(),
                cfg.thresholdLow(), cfg.thresholdMid(), cfg.thresholdHigh(),
                cfg.tierLowEnabled(), cfg.tierLowIntensity(),
                cfg.tierMidEnabled(), cfg.tierMidIntensity(),
                cfg.tierHighEnabled(), cfg.tierHighIntensity(),
                cfg.punishEnabled(), cfg.wardenEnabled(), cfg.resetOnPunish(),
                cfg.sonicBoomDamage(), cfg.shriekRadius(), cfg.wardenDistance(),
                cfg.darknessDuration(), cfg.slownessDuration(), cfg.slownessAmplifier());
        SculkPactConfig.setForDebug(cfg);
        source.sendSuccess(() -> Component.translatable("command.sculkpact.debug.off"), true);
        SculkPact.LOGGER.info("[sculkpact] debug OFF");
        return 1;
    }

    private static int debugStatus(CommandSourceStack source) {
        SculkPactConfig cfg = SculkPactConfig.get();
        source.sendSuccess(() -> Component.translatable(
                "command.sculkpact.debug.status", cfg.debug(), cfg.debugLogVibration()), false);
        return 1;
    }

    private static int listTraders(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        java.util.List<EchoTrader> all = new java.util.ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            all.addAll(level.getEntitiesOfClass(EchoTrader.class,
                    new net.minecraft.world.phys.AABB(
                            Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY,
                            Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY)));
        }
        if (all.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("command.sculkpact.traders.none"), false);
        } else {
            int total = all.size();
            for (EchoTrader t : all) {
                source.sendSuccess(() -> Component.translatable(
                        "command.sculkpact.traders.line",
                        t.getId(),
                        String.format("%.1f / %.1f / %.1f", t.getX(), t.getY(), t.getZ()),
                        t.level().dimension().location(),
                        t.getEcho(), String.format("%.1f", t.getAlert()),
                        t.currentTier().name()), false);
            }
            source.sendSuccess(() -> Component.translatable("command.sculkpact.traders.summary", total), false);
        }
        return 1;
    }
}
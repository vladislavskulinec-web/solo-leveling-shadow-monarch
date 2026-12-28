package com.shadowmonarch.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.shadowmonarch.item.ModItems;
import com.shadowmonarch.system.PlayerProgression;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.WolfEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

public final class ShadowCommands {
    private ShadowCommands() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("sl")
                .then(CommandManager.literal("stats").executes(ctx -> showStats(ctx.getSource().getPlayer())))
                .then(CommandManager.literal("rank").executes(ctx -> showRank(ctx.getSource().getPlayer())))
                .then(CommandManager.literal("allocate")
                        .then(CommandManager.argument("stat", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    builder.suggest("str"); builder.suggest("agi"); builder.suggest("vit");
                                    builder.suggest("int"); builder.suggest("per"); return builder.buildFuture();
                                })
                                .executes(ctx -> allocate(ctx.getSource().getPlayer(), StringArgumentType.getString(ctx, "stat")))))
                .then(CommandManager.literal("quest").then(CommandManager.literal("daily")
                        .executes(ctx -> dailyQuest(ctx.getSource().getPlayer()))))
                .then(CommandManager.literal("dungeon").then(CommandManager.literal("enter")
                        .executes(ctx -> enterDungeon(ctx.getSource().getPlayer())))
                        .then(CommandManager.literal("exit").executes(ctx -> exitDungeon(ctx.getSource().getPlayer()))))
                .then(CommandManager.literal("skill").then(CommandManager.literal("dash")
                        .executes(ctx -> dash(ctx.getSource().getPlayer()))))
                .then(CommandManager.literal("shadow").then(CommandManager.literal("summon")
                        .executes(ctx -> summonShadow(ctx.getSource().getPlayer())))));
    }

    private static int showStats(ServerPlayerEntity player) {
        player.sendMessage(Text.literal("§b§l[SOLO LEVELING — СТАТУС ГРАВЦЯ]"), false);
        player.sendMessage(Text.literal("§7Рівень: §f" + player.experienceLevel + "   §7Ранг: §e" + PlayerProgression.rank(player)), false);
        String[] labels = PlayerProgression.LABELS;
        for (int i = 0; i < PlayerProgression.STATS.length; i++) {
            player.sendMessage(Text.literal("§f" + labels[i] + ": §b" + PlayerProgression.get(player, PlayerProgression.STATS[i])), false);
        }
        player.sendMessage(Text.literal("§7Вільні очки: §a" + PlayerProgression.availablePoints(player)), false);
        return 1;
    }

    private static int showRank(ServerPlayerEntity player) {
        player.sendMessage(Text.literal("§b[СИСТЕМА] §fТвій ранг мисливця: §e" + PlayerProgression.rank(player)), false);
        return 1;
    }

    private static int allocate(ServerPlayerEntity player, String stat) {
        String key = stat.toLowerCase();
        if (!java.util.Arrays.asList(PlayerProgression.STATS).contains(key)) {
            player.sendMessage(Text.literal("§cНевідома характеристика. Доступно: str, agi, vit, int, per."), false);
            return 0;
        }
        if (PlayerProgression.availablePoints(player) < 1) {
            player.sendMessage(Text.literal("§cНедостатньо вільних очок характеристик."), false);
            return 0;
        }
        PlayerProgression.set(player, key, PlayerProgression.get(player, key) + 1);
        PlayerProgression.applyBonuses(player);
        player.sendMessage(Text.literal("§a[СИСТЕМА] §fХарактеристику §e" + key.toUpperCase() + " §fпідвищено!"), false);
        return 1;
    }

    private static int dailyQuest(ServerPlayerEntity player) {
        player.sendMessage(Text.literal("§b[ЩОДЕННЕ ЗАВДАННЯ] §fПереможи 5 ворожих істот. Нагорода: §eдосвід та Ядро тіні§f."), false);
        player.sendMessage(Text.literal("§7Статус: система завдань буде розширена в наступному оновленні."), false);
        return 1;
    }

    private static int enterDungeon(ServerPlayerEntity player) {
        if (player.getScoreboardTags().contains("sl_dungeon_active")) {
            player.sendMessage(Text.literal("§cТи вже перебуваєш у підземеллі."), false);
            return 0;
        }
        player.addScoreboardTag("sl_dungeon_active");
        var world = player.getServerWorld();
        Vec3d forward = player.getRotationVec(1.0F).normalize();
        for (int i = 1; i <= 3; i++) {
            ZombieEntity zombie = EntityType.ZOMBIE.create(world);
            if (zombie != null) {
                Vec3d pos = player.getPos().add(forward.multiply(3 + i)).add(i - 2, 0, 0);
                zombie.refreshPositionAndAngles(pos.x, pos.y, pos.z, player.getYaw(), 0);
                zombie.setCustomName(Text.literal("§5Монстр підземелля"));
                world.spawnEntity(zombie);
            }
        }
        player.sendMessage(Text.literal("§5[ПІДЗЕМЕЛЛЯ] §fВорота відкрито! Переможи монстрів."), false);
        return 1;
    }

    private static int exitDungeon(ServerPlayerEntity player) {
        if (!player.getScoreboardTags().contains("sl_dungeon_active")) {
            player.sendMessage(Text.literal("§cТи не перебуваєш у підземеллі."), false);
            return 0;
        }
        player.removeScoreboardTag("sl_dungeon_active");
        player.sendMessage(Text.literal("§7Ти залишив підземелля."), false);
        return 1;
    }

    private static int dash(ServerPlayerEntity player) {
        long now = player.getServerWorld().getTime();
        long cooldownUntil = 0;
        for (String tag : player.getScoreboardTags()) if (tag.startsWith("sl_dash_cd_")) {
            try { cooldownUntil = Long.parseLong(tag.substring("sl_dash_cd_".length())); }
            catch (NumberFormatException ignored) { cooldownUntil = 0; }
        }
        if (now < cooldownUntil) {
            player.sendMessage(Text.literal("§cРивок перезаряджається ще " + ((cooldownUntil - now + 19) / 20) + " с."), true);
            return 0;
        }
        long cooldown = Math.max(20, 100 - PlayerProgression.get(player, "int"));
        player.getScoreboardTags().stream().filter(tag -> tag.startsWith("sl_dash_cd_")).toList().forEach(player::removeScoreboardTag);
        player.addScoreboardTag("sl_dash_cd_" + (now + cooldown));
        Vec3d direction = player.getRotationVec(1.0F).normalize().multiply(1.5).add(0, 0.25, 0);
        player.addVelocity(direction.x, direction.y, direction.z);
        player.sendMessage(Text.literal("§b[НАВИЧКА] §fРивок!"), true);
        return 1;
    }

    private static int summonShadow(ServerPlayerEntity player) {
        int current = 0;
        for (String tag : player.getScoreboardTags()) if (tag.startsWith("sl_shadow_count_")) {
            try { current = Integer.parseInt(tag.substring("sl_shadow_count_".length())); }
            catch (NumberFormatException ignored) { current = 0; }
        }
        if (current >= 3) {
            player.sendMessage(Text.literal("§cЛіміт початкової армії тіней — 3 воїни."), false);
            return 0;
        }
        WolfEntity shadow = EntityType.WOLF.create(player.getServerWorld());
        if (shadow == null) return 0;
        Vec3d pos = player.getPos().add(player.getRotationVec(1.0F).multiply(1.5));
        shadow.refreshPositionAndAngles(pos.x, pos.y, pos.z, player.getYaw(), 0);
        shadow.setTamed(true);
        shadow.setOwner(player);
        shadow.setCustomName(Text.literal("§8Тіньовий воїн"));
        shadow.setCustomNameVisible(true);
        shadow.setPersistent();
        player.getServerWorld().spawnEntity(shadow);
        player.getScoreboardTags().stream().filter(tag -> tag.startsWith("sl_shadow_count_")).toList().forEach(player::removeScoreboardTag);
        player.addScoreboardTag("sl_shadow_count_" + (current + 1));
        player.sendMessage(Text.literal("§5[МОНАРХ ТІНЕЙ] §fТіньового воїна піднято! §7(" + (current + 1) + "/3)"), false);
        return 1;
    }
}

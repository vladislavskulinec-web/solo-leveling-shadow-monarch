package com.shadowmonarch.system;

import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class PlayerProgression {
    private PlayerProgression() {}

    public static final String[] STATS = {"str", "agi", "vit", "int", "per"};
    public static final String[] LABELS = {"Сила", "Спритність", "Живучість", "Інтелект", "Сприйняття"};

    public static int get(ServerPlayerEntity player, String stat) {
        String prefix = "sl_" + stat.toLowerCase() + "_";
        for (String tag : player.getScoreboardTags()) {
            if (tag.startsWith(prefix)) {
                try { return Integer.parseInt(tag.substring(prefix.length())); }
                catch (NumberFormatException ignored) { return 0; }
            }
        }
        return 0;
    }

    public static void set(ServerPlayerEntity player, String stat, int value) {
        String prefix = "sl_" + stat.toLowerCase() + "_";
        player.getScoreboardTags().stream().filter(tag -> tag.startsWith(prefix)).toList()
                .forEach(player::removeScoreboardTag);
        player.addScoreboardTag(prefix + Math.max(0, value));
    }

    public static int totalStats(ServerPlayerEntity player) {
        int total = 0;
        for (String stat : STATS) total += get(player, stat);
        return total;
    }

    public static int availablePoints(ServerPlayerEntity player) {
        int earned = Math.max(0, player.experienceLevel) * 3;
        return Math.max(0, earned - totalStats(player));
    }

    public static String rank(ServerPlayerEntity player) {
        int level = player.experienceLevel;
        if (level >= 100) return "Національний";
        if (level >= 75) return "S";
        if (level >= 50) return "A";
        if (level >= 35) return "B";
        if (level >= 20) return "C";
        if (level >= 10) return "D";
        return "E";
    }

    public static void applyBonuses(ServerPlayerEntity player) {
        double strength = get(player, "str");
        double agility = get(player, "agi");
        double vitality = get(player, "vit");
        double perception = get(player, "per");
        EntityAttributeInstance damage = player.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        EntityAttributeInstance speed = player.getAttributeInstance(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        EntityAttributeInstance health = player.getAttributeInstance(EntityAttributes.GENERIC_MAX_HEALTH);
        EntityAttributeInstance luck = player.getAttributeInstance(EntityAttributes.GENERIC_LUCK);
        if (damage != null) damage.setBaseValue(1.0 + strength * 0.6);
        if (speed != null) speed.setBaseValue(0.1 + Math.min(agility, 50) * 0.0015);
        if (health != null) {
            double max = 20.0 + vitality;
            health.setBaseValue(max);
            if (player.getHealth() > max) player.setHealth((float) max);
        }
        if (luck != null) luck.setBaseValue(perception * 0.1);
    }

    public static void grantLevelReward(ServerPlayerEntity player) {
        player.sendMessage(Text.literal("§b[СИСТЕМА] §fОтримано §e3 §fочки характеристик! Використай §a/sl stats§f."), false);
    }
}

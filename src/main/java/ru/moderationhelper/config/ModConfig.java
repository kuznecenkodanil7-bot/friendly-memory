package ru.moderationhelper.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import ru.moderationhelper.ModerationHelperClient;
import ru.moderationhelper.stats.SessionStats;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * JSON config stored in .minecraft/config/moderation_helper_gui.json
 */
public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("moderation_helper_gui.json");

    public boolean obsEnabled = false;
    public String obsHost = "localhost";
    public int obsPort = 4455;
    public String obsPassword = "";

    public int maxRecentPlayers = 12;

    /** DELETE / ARCHIVE / OFF */
    public String screenshotCleanupMode = "DELETE";
    public int screenshotRetentionDays = 30;
    public String screenshotsFolder = "moderation_screenshots";

    /** Command sent when the moderator presses the check button. */
    public String checkCommandTemplate = "/check {nick}";

    /** Tell-message sent immediately after /check. {nick} is replaced with the target nickname. */
    public String checkTellTemplate = "/tell {nick} Здравствуйте, проверка на читы. В течении 5 минут жду ваш Anydesk(наилучший вариант, скачать можно в любом браузере)/Discord. Также сообщаю, что в случае признания на наличие чит-клиентов срок бана составит 20 дней, вместо 30.";

    public List<String> quickWarnReasons = new ArrayList<>(List.of(
            "2.1 - предупреждение"
    ));

    public List<String> quickMuteReasons = new ArrayList<>(List.of(
            "2.2 - Запрещено оскорблять кого-либо/что-либо",
            "2.3 - Запрещено оскорблять родных",
            "2.4 - Запрещены сообщения сексуального характера",
            "2.5 - Запрещено неадекватное поведение",
            "2.6 - Запрещена реклама любых серверов и сторонних ресурсов",
            "2.7 - Запрещена пропаганда/агитация ненависти и вражды",
            "2.8 - Запрещены сторонние ссылки/реклама стримов и видео",
            "2.9 - Запрещена выдача себя за администратора сервера",
            "2.10 - Запрещены угрозы не по игровому процессу",
            "2.11 - Запрещено угрожать наказанием без причины",
            "2.12 - Запрещено обсуждать политику",
            "2.13 - Запрещено введение игроков в заблуждение",
            "2.14 - Запрещено попрошайничество у администрации",
            "2.15 - Запрещены помехи в голосовом чате"
    ));

    public List<String> quickBanReasons = new ArrayList<>(List.of(
            "2.2 - Оскорбления: бан 1-7d / 2d",
            "2.3 - Оскорбление родных: бан 7d / 3d",
            "2.6 - Реклама серверов/сторонних ресурсов: бан 1-14d",
            "2.7 - Пропаганда/агитация ненависти: бан 3d",
            "3.1 - Запрещённый никнейм: бан навсегда",
            "4.1 - Донатеры обязаны иметь доказательства: бан 5d/15d/20d/30d"
    ));

    public List<String> quickIpBanReasons = new ArrayList<>(List.of(
            "3.3 - Любая торговля за реальные деньги: ipban 30d",
            "3.6 - Использование багов/лаг-машины: ipban 1-15d",
            "3.7 - Использование/хранение стороннего ПО: ipban 30d/20d/15d/7d",
            "3.8 - Обход бана за читы: ipban 30d",
            "3.9 - Подстрекательство к нарушению правил: ipban 3d",
            "3.10 - Тим с игроком со сторонним ПО: ipban 15d"
    ));

    public List<String> quickMuteDurations = new ArrayList<>(List.of(
            "1h", "2h", "4h", "6h", "8h", "9h", "12h", "1d", "3d", "5d", "7d"
    ));

    public List<String> quickBanDurations = new ArrayList<>(List.of(
            "2d", "3d", "5d", "7d", "14d", "15d", "20d", "30d", "perm"
    ));

    public List<String> quickIpBanDurations = new ArrayList<>(List.of(
            "1d", "3d", "7d", "15d", "20d", "30d"
    ));

    /** Backward-compatible field from older configs. New UI uses lists above. */
    public List<String> quickReasons = new ArrayList<>(List.of("2.1", "2.2", "2.3", "3.7", "3.8", "4.1"));

    public static ModConfig load() {
        try {
            if (!Files.exists(CONFIG_PATH)) {
                ModConfig defaults = new ModConfig();
                defaults.save();
                return defaults;
            }
            try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
                ModConfig config = GSON.fromJson(reader, ModConfig.class);
                if (config == null) {
                    config = new ModConfig();
                }
                config.normalize();
                config.save();
                return config;
            }
        } catch (Exception e) {
            ModerationHelperClient.LOGGER.error("Failed to load config, using defaults", e);
            return new ModConfig();
        }
    }

    public void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            ModerationHelperClient.LOGGER.error("Failed to save config", e);
        }
    }

    public List<String> reasonsFor(SessionStats.PunishmentType type) {
        return switch (type) {
            case WARN -> quickWarnReasons;
            case MUTE -> quickMuteReasons;
            case BAN -> quickBanReasons;
            case IPBAN -> quickIpBanReasons;
        };
    }

    public List<String> durationsFor(SessionStats.PunishmentType type) {
        return switch (type) {
            case WARN -> List.of();
            case MUTE -> quickMuteDurations;
            case BAN -> quickBanDurations;
            case IPBAN -> quickIpBanDurations;
        };
    }

    private void normalize() {
        if (maxRecentPlayers < 1) maxRecentPlayers = 1;
        if (maxRecentPlayers > 30) maxRecentPlayers = 30;
        if (screenshotRetentionDays < 1) screenshotRetentionDays = 30;
        if (screenshotsFolder == null || screenshotsFolder.isBlank()) screenshotsFolder = "moderation_screenshots";
        if (checkCommandTemplate == null || checkCommandTemplate.isBlank()) checkCommandTemplate = "/check {nick}";
        if (checkTellTemplate == null || checkTellTemplate.isBlank()) checkTellTemplate = new ModConfig().checkTellTemplate;
        if (quickReasons == null || quickReasons.isEmpty()) quickReasons = new ModConfig().quickReasons;
        if (quickWarnReasons == null || quickWarnReasons.isEmpty()) quickWarnReasons = new ModConfig().quickWarnReasons;
        if (quickMuteReasons == null || quickMuteReasons.isEmpty()) quickMuteReasons = new ModConfig().quickMuteReasons;
        if (quickBanReasons == null || quickBanReasons.isEmpty()) quickBanReasons = new ModConfig().quickBanReasons;
        if (quickIpBanReasons == null || quickIpBanReasons.isEmpty()) quickIpBanReasons = new ModConfig().quickIpBanReasons;
        if (quickMuteDurations == null || quickMuteDurations.isEmpty()) quickMuteDurations = new ModConfig().quickMuteDurations;
        if (quickBanDurations == null || quickBanDurations.isEmpty()) quickBanDurations = new ModConfig().quickBanDurations;
        if (quickIpBanDurations == null || quickIpBanDurations.isEmpty()) quickIpBanDurations = new ModConfig().quickIpBanDurations;
        if (screenshotCleanupMode == null) screenshotCleanupMode = "DELETE";
        screenshotCleanupMode = screenshotCleanupMode.trim().toUpperCase();
        if (!List.of("DELETE", "ARCHIVE", "OFF").contains(screenshotCleanupMode)) screenshotCleanupMode = "DELETE";
    }
}

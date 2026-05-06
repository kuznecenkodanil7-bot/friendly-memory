package ru.moderationhelper.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import ru.moderationhelper.ModerationHelperClient;
import ru.moderationhelper.screenshot.PendingScreenshot;
import ru.moderationhelper.stats.SessionStats;

import java.util.List;

public final class ReasonScreen extends Screen {
    private final String nick;
    private final SessionStats.PunishmentType type;
    private final String duration;
    private final PendingScreenshot pendingScreenshot;
    private TextFieldWidget reasonField;
    private String error = "";
    private String selectedDescription = "";

    public ReasonScreen(String nick, SessionStats.PunishmentType type, String duration, PendingScreenshot pendingScreenshot) {
        super(Text.literal("Выбор причины"));
        this.nick = nick;
        this.type = type;
        this.duration = duration;
        this.pendingScreenshot = pendingScreenshot;
    }

    @Override
    protected void init() {
        int panelW = Math.min(560, width - 40);
        int panelH = Math.min(350, height - 40);
        int x = (width - panelW) / 2;
        int y = (height - panelH) / 2;

        reasonField = new TextFieldWidget(textRenderer, x + 26, y + 92, panelW - 52, 22, Text.literal("reason"));
        reasonField.setMaxLength(96);
        reasonField.setPlaceholder(Text.literal("Причина наказания, например 2.2 или 3.7"));
        addDrawableChild(reasonField);
        setInitialFocus(reasonField);

        addQuickReasonButtons(x + 26, y + 136, panelW - 52);

        addDrawableChild(ButtonWidget.builder(Text.literal("Выдать наказание"), b -> punish())
                .dimensions(x + 26, y + panelH - 42, 150, 24).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Назад"), b -> {
            if (type == SessionStats.PunishmentType.WARN) {
                MinecraftClient.getInstance().setScreen(new PunishmentScreen(nick, pendingScreenshot));
            } else {
                MinecraftClient.getInstance().setScreen(new DurationScreen(nick, type, pendingScreenshot));
            }
        }).dimensions(x + 186, y + panelH - 42, 90, 24).build());
    }

    private void addQuickReasonButtons(int x, int y, int availableW) {
        List<String> reasons = ModerationHelperClient.CONFIG.reasonsFor(type);
        int currentX = x;
        int currentY = y;
        int maxY = y + 98;
        for (String reason : reasons) {
            String code = extractReasonCode(reason);
            int w = Math.min(72, Math.max(46, textRenderer.getWidth(code) + 18));
            if (currentX + w > x + availableW) {
                currentX = x;
                currentY += 24;
            }
            if (currentY > maxY) break;
            addDrawableChild(ButtonWidget.builder(Text.literal(code), b -> {
                reasonField.setText(code);
                selectedDescription = reason;
            }).dimensions(currentX, currentY, w, 20).build());
            currentX += w + 6;
        }
    }

    private void punish() {
        String reason = reasonField.getText().trim();
        if (reason.isBlank()) {
            error = "Причина не может быть пустой.";
            return;
        }

        String command = buildCommand(reason);
        ModerationHelperClient.sendCommandOrMessage(command);
        ModerationHelperClient.STATS.increment(type);
        ModerationHelperClient.RECENT_PLAYERS.add(nick);
        ModerationHelperClient.SCREENSHOTS.finishScreenshot(pendingScreenshot, type, duration, reason);

        if (type == SessionStats.PunishmentType.IPBAN && !reason.equalsIgnoreCase("3.8")) {
            ModerationHelperClient.OBS.stopRecording();
        }

        MinecraftClient.getInstance().setScreen(null);
    }

    private String buildCommand(String reason) {
        // Server format requested by the user: /warn nick, /mute nick time, /ban nick time, /ipban nick time.
        // The rule number/text is still appended as a reason, because it is needed for moderation history and screenshots.
        if (type == SessionStats.PunishmentType.WARN) {
            return "/warn " + nick + " " + reason;
        }
        return "/" + type.command() + " " + nick + " " + duration + " " + reason;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        renderBackground(context, mouseX, mouseY, deltaTicks);
        int panelW = Math.min(560, width - 40);
        int panelH = Math.min(350, height - 40);
        int x = (width - panelW) / 2;
        int y = (height - panelH) / 2;

        context.fill(0, 0, width, height, 0x99000000);
        GuiUtil.panel(context, x, y, panelW, panelH);
        GuiUtil.title(context, client, type.displayName() + " для " + nick, x + 26, y + 20);
        GuiUtil.label(context, client, "Кого наказываем: §b" + nick, x + 26, y + 42);
        if (type == SessionStats.PunishmentType.WARN) {
            GuiUtil.label(context, client, "Команда: §b/warn " + nick + " <причина>", x + 26, y + 62);
        } else {
            GuiUtil.label(context, client, "Время: §b" + duration + "§r  Команда: §b/" + type.command() + " " + nick + " " + duration + " <причина>", x + 26, y + 62);
        }
        GuiUtil.muted(context, client, categoryTitle(), x + 26, y + 126);
        if (!selectedDescription.isBlank()) {
            GuiUtil.muted(context, client, shorten("Выбрано: " + selectedDescription, 86), x + 26, y + panelH - 66);
        }
        if (!error.isBlank()) {
            context.drawText(textRenderer, Text.literal(error), x + 26, y + panelH - 56, 0xFFFF6666, false);
        }
        super.render(context, mouseX, mouseY, deltaTicks);
    }

    private String categoryTitle() {
        return switch (type) {
            case WARN -> "Причины предупреждений:";
            case MUTE -> "Причины мутов:";
            case BAN -> "Причины банов:";
            case IPBAN -> "Причины IP-банов:";
        };
    }

    private static String extractReasonCode(String reason) {
        if (reason == null || reason.isBlank()) return "?";
        String trimmed = reason.trim();
        int space = trimmed.indexOf(' ');
        return space > 0 ? trimmed.substring(0, space) : trimmed;
    }

    private static String shorten(String value, int maxChars) {
        if (value == null || value.length() <= maxChars) return value == null ? "" : value;
        return value.substring(0, Math.max(0, maxChars - 3)) + "...";
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

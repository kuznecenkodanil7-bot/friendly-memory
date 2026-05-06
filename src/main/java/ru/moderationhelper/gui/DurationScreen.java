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
import java.util.regex.Pattern;

public final class DurationScreen extends Screen {
    /**
     * Server durations are usually Nd/Nh. Permanent bans are allowed through perm/permanent/forever.
     */
    private static final Pattern DURATION_PATTERN = Pattern.compile("^([1-9][0-9]*(d|h)|perm|permanent|forever)$", Pattern.CASE_INSENSITIVE);

    private final String nick;
    private final SessionStats.PunishmentType type;
    private final PendingScreenshot pendingScreenshot;
    private TextFieldWidget durationField;
    private String error = "";

    public DurationScreen(String nick, SessionStats.PunishmentType type, PendingScreenshot pendingScreenshot) {
        super(Text.literal("Выбор времени"));
        this.nick = nick;
        this.type = type;
        this.pendingScreenshot = pendingScreenshot;
    }

    @Override
    protected void init() {
        int panelW = Math.min(430, width - 40);
        int panelH = 230;
        int x = (width - panelW) / 2;
        int y = (height - panelH) / 2;

        durationField = new TextFieldWidget(textRenderer, x + 26, y + 82, panelW - 52, 22, Text.literal("duration"));
        durationField.setMaxLength(16);
        durationField.setPlaceholder(Text.literal("Например: 7d, 12h или perm"));
        durationField.setText("");
        addDrawableChild(durationField);
        setInitialFocus(durationField);

        addQuickDurationButtons(x + 26, y + 116, panelW - 52);

        addDrawableChild(ButtonWidget.builder(Text.literal("Дальше"), b -> next())
                .dimensions(x + 26, y + panelH - 42, 110, 24).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Назад"), b -> MinecraftClient.getInstance().setScreen(new PunishmentScreen(nick, pendingScreenshot)))
                .dimensions(x + 146, y + panelH - 42, 90, 24).build());
    }

    private void addQuickDurationButtons(int x, int y, int availableW) {
        List<String> durations = ModerationHelperClient.CONFIG.durationsFor(type);
        int currentX = x;
        int currentY = y;
        int maxY = y + 50;
        for (String duration : durations) {
            int w = Math.min(64, Math.max(42, textRenderer.getWidth(duration) + 18));
            if (currentX + w > x + availableW) {
                currentX = x;
                currentY += 24;
            }
            if (currentY > maxY) break;
            addDrawableChild(ButtonWidget.builder(Text.literal(duration), b -> durationField.setText(duration))
                    .dimensions(currentX, currentY, w, 20).build());
            currentX += w + 6;
        }
    }

    private void next() {
        String duration = durationField.getText().trim().toLowerCase();
        if (!DURATION_PATTERN.matcher(duration).matches()) {
            error = "Формат: число + d/h или perm. Пример: 7d, 12h, perm";
            return;
        }
        MinecraftClient.getInstance().setScreen(new ReasonScreen(nick, type, duration, pendingScreenshot));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        renderBackground(context, mouseX, mouseY, deltaTicks);
        int panelW = Math.min(430, width - 40);
        int panelH = 230;
        int x = (width - panelW) / 2;
        int y = (height - panelH) / 2;

        context.fill(0, 0, width, height, 0x99000000);
        GuiUtil.panel(context, x, y, panelW, panelH);
        GuiUtil.title(context, client, type.displayName() + " для " + nick, x + 26, y + 20);
        GuiUtil.label(context, client, "Кого наказываем: §b" + nick, x + 26, y + 42);
        GuiUtil.label(context, client, "Время: d — дни, h — часы, perm — навсегда", x + 26, y + 62);
        GuiUtil.muted(context, client, "Быстрые сроки:", x + 26, y + 106);
        if (!error.isBlank()) {
            context.drawText(textRenderer, Text.literal(error), x + 26, y + panelH - 58, 0xFFFF6666, false);
        }
        super.render(context, mouseX, mouseY, deltaTicks);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

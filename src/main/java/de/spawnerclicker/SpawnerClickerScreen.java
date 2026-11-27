package de.spawnerclicker;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Einstellungsmenü: Ein/Aus, Intervall als Zahl und Schnellauswahl-Knöpfe. */
public class SpawnerClickerScreen extends Screen {

    private final Screen parent;
    private ButtonWidget toggleButton;
    private TextFieldWidget secondsField;
    private Text status = Text.empty();

    /** Schnellauswahl in Sekunden */
    private static final double[] PRESETS = {2, 5, 10, 30, 60, 120, 300};

    public SpawnerClickerScreen(Screen parent) {
        super(Text.literal("Spawner Clicker – Einstellungen"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        SpawnerClickerConfig cfg = SpawnerClickerConfig.get();
        int cx = width / 2;
        int y = height / 2 - 70;

        // Ein/Aus
        toggleButton = addDrawableChild(ButtonWidget.builder(toggleText(), b -> {
            cfg.enabled = !cfg.enabled;
            SpawnerClickerConfig.save();
            SpawnerClickerClient.resetState();
            b.setMessage(toggleText());
        }).dimensions(cx - 100, y, 200, 20).build());

        // Eigenes Intervall in Sekunden
        y += 40;
        secondsField = new TextFieldWidget(textRenderer, cx - 100, y, 130, 20, Text.literal("Sekunden"));
        secondsField.setMaxLength(8);
        secondsField.setText(trim(cfg.intervalSeconds));
        addDrawableChild(secondsField);

        addDrawableChild(ButtonWidget.builder(Text.literal("Übernehmen"), b -> applyField())
                .dimensions(cx + 35, y, 65, 20).build());

        // Schnellauswahl
        y += 30;
        int bw = 54, gap = 4;
        int perRow = 4;
        for (int i = 0; i < PRESETS.length; i++) {
            double s = PRESETS[i];
            int row = i / perRow, col = i % perRow;
            int rowCount = Math.min(perRow, PRESETS.length - row * perRow);
            int rowWidth = rowCount * bw + (rowCount - 1) * gap;
            int x = cx - rowWidth / 2 + col * (bw + gap);
            addDrawableChild(ButtonWidget.builder(Text.literal(SpawnerClickerConfig.format(s)), b -> {
                cfg.setIntervalSeconds(s);
                SpawnerClickerConfig.save();
                secondsField.setText(trim(cfg.intervalSeconds));
                status = Text.literal("Gespeichert: alle " + SpawnerClickerConfig.format(cfg.intervalSeconds)).formatted(Formatting.GREEN);
            }).dimensions(x, y + row * 24, bw, 20).build());
        }

        // Fertig
        addDrawableChild(ButtonWidget.builder(Text.literal("Fertig"), b -> close())
                .dimensions(cx - 100, y + 60, 200, 20).build());
    }

    private void applyField() {
        SpawnerClickerConfig cfg = SpawnerClickerConfig.get();
        try {
            double s = Double.parseDouble(secondsField.getText().trim().replace(',', '.'));
            cfg.setIntervalSeconds(s);
            SpawnerClickerConfig.save();
            secondsField.setText(trim(cfg.intervalSeconds));
            status = Text.literal("Gespeichert: alle " + SpawnerClickerConfig.format(cfg.intervalSeconds)).formatted(Formatting.GREEN);
        } catch (NumberFormatException e) {
            status = Text.literal("Bitte eine Zahl eingeben (z. B. 2 oder 120)").formatted(Formatting.RED);
        }
    }

    private Text toggleText() {
        boolean on = SpawnerClickerConfig.get().enabled;
        return Text.literal("Mod: ").append(Text.literal(on ? "AN" : "AUS").formatted(on ? Formatting.GREEN : Formatting.RED));
    }

    private static String trim(double d) {
        return d == Math.floor(d) ? String.valueOf((int) d) : String.valueOf(d);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int cx = width / 2;
        int y = height / 2 - 70;
        context.drawCenteredTextWithShadow(textRenderer, title, cx, y - 20, 0xFFFFFFFF);
        context.drawTextWithShadow(textRenderer,
                Text.literal("Dropper-Klick alle (Sekunden): " + SpawnerClickerConfig.format(SpawnerClickerConfig.get().intervalSeconds)),
                cx - 100, y + 28, 0xFFAAAAAA);
        context.drawCenteredTextWithShadow(textRenderer, status, cx, y + 150, 0xFFFFFFFF);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

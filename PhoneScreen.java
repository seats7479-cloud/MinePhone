package com.minephone.client;

import com.minephone.MinePhone;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import java.util.*;

public class PhoneScreen extends Screen {
    private static final int W = 140, H = 224;
    private static final int[] WALLS = {0xFF2A1470, 0xFF0F4C5C, 0xFF5C1A2E, 0xFF1E4D2B};
    private static long watchStart, watchTotal;
    private String app = "lock", to = null, result = "";
    private TextFieldWidget field;
    private int x, y;

    public PhoneScreen() { super(Text.literal("MineOS")); }

    @Override public boolean shouldPause() { return false; }

    private void open(String next) { app = next; to = null; result = ""; clearAndInit(); }

    void button(String label, int bx, int by, int bw, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> action.run())
                .dimensions(x + bx, y + by, bw, 18).build());
    }

    void input(int by, String hint) {
        field = addDrawableChild(new TextFieldWidget(textRenderer, x + 10, y + by, W - 20, 18, Text.literal(hint)));
        field.setMaxLength(120);
        field.setPlaceholder(Text.literal(hint));
    }

    private List<String> notes() {
        return new ArrayList<>(Arrays.stream(PhoneData.get("notes", "").split("\n")).filter(n -> !n.isEmpty()).toList());
    }

    @Override
    protected void init() {
        x = (width - W) / 2;
        y = (height - H) / 2;
        if (app.equals("lock")) { button("Desbloquear", 25, 180, 90, () -> open("home")); return; }
        if (app.equals("home")) {
            List<String> apps = Apps.installed();
            apps.addAll(List.of("Tienda", "Ajustes", "Avisos"));
            for (int i = 0; i < apps.size(); i++) {
                String a = apps.get(i);
                button(a, 6 + (i % 2) * 65, 40 + (i / 2) * 20, 63, () -> open(a));
            }
            return;
        }
        button("< Inicio", 40, H - 24, 60, () -> open("home"));
        switch (app) {
            case "Calculadora" -> {
                input(40, "(2+3)*4");
                button("=", 45, 64, 50, () -> result = Calc.eval(field.getText()));
            }
            case "Notas" -> {
                input(24, "Nueva nota");
                button("Guardar", 10, 46, 58, () -> {
                    if (field.getText().isBlank()) return;
                    List<String> n = notes(); n.add(0, field.getText());
                    PhoneData.set("notes", String.join("\n", n)); clearAndInit();
                });
                button("Borrar 1ª", 72, 46, 58, () -> {
                    List<String> n = notes();
                    if (n.isEmpty()) return;
                    n.remove(0); PhoneData.set("notes", String.join("\n", n));
                });
            }
            case "Mensajes" -> {
                if (to == null) {
                    int row = 0;
                    for (var entry : client.getNetworkHandler().getPlayerList()) {
                        String name = entry.getProfile().getName();
                        if (name.equals(client.player.getGameProfile().getName()) || row >= 4) continue;
                        button(name, 10, 34 + 20 * row++, W - 20, () -> { to = name; clearAndInit(); });
                    }
                } else {
                    input(34, "Para " + to);
                    button("Enviar", 45, 56, 50, () -> {
                        if (field.getText().isBlank()) return;
                        client.player.networkHandler.sendChatCommand("msg " + to + " " + field.getText());
                        result = "Enviado a " + to;
                        field.setText("");
                    });
                }
            }
            case "Reloj" -> {
                button("Iniciar / Parar", 20, 90, 100, () -> {
                    if (watchStart == 0) watchStart = System.currentTimeMillis();
                    else { watchTotal += System.currentTimeMillis() - watchStart; watchStart = 0; }
                });
                button("Reiniciar", 35, 112, 70, () -> { watchStart = 0; watchTotal = 0; });
            }
            case "Ajustes" -> {
                button("Modo claro / oscuro", 10, 40, 120, () ->
                        PhoneData.set("light", Boolean.toString(!light())));
                button("Cambiar fondo", 10, 64, 120, () ->
                        PhoneData.set("wall", Integer.toString((wall() + 1) % WALLS.length)));
            }
            default -> {}
        }
        Apps.init(this, app);
    }

    void refresh() { clearAndInit(); }
    String text() { return field.getText(); }
    void message(String name) { app = "Mensajes"; to = name; result = ""; clearAndInit(); }

    private boolean light() { return Boolean.parseBoolean(PhoneData.get("light", "false")); }

    private int wall() {
        try { return Math.floorMod(Integer.parseInt(PhoneData.get("wall", "0")), WALLS.length); }
        catch (NumberFormatException e) { return 0; }
    }

    @Override
    public void renderBackground(DrawContext g, int mx, int my, float delta) {
        super.renderBackground(g, mx, my, delta);
        g.fill(x - 5, y - 5, x + W + 5, y + H + 5, 0xFF77737F);
        g.fill(x - 2, y - 2, x + W + 2, y + H + 2, 0xFF000000);
        boolean wallView = app.equals("lock") || app.equals("home");
        g.fill(x, y, x + W, y + H, wallView ? WALLS[wall()] : light() ? 0xFFE8E6EE : 0xFF17161D);
    }

    void center(DrawContext g, String t, int ty, int color) {
        g.drawText(textRenderer, t, x + (W - textRenderer.getWidth(t)) / 2, y + ty, color, false);
    }

    @Override
    public void render(DrawContext g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        var stack = client.player.getMainHandStack().isOf(MinePhone.PHONE.get())
                ? client.player.getMainHandStack() : client.player.getOffHandStack();
        if (!stack.isOf(MinePhone.PHONE.get()) || stack.getDamage() >= 99) { close(); return; }
        boolean wallView = app.equals("lock") || app.equals("home");
        int color = !wallView && light() ? 0xFF111111 : 0xFFFFFFFF;
        long day = client.world.getTimeOfDay();
        String time = String.format("%02d:%02d", (day / 1000 + 6) % 24, (day % 1000) * 60 / 1000);
        g.drawText(textRenderer, time, x + 6, y + 5, color, false);
        g.drawText(textRenderer, (100 - stack.getDamage()) + "%", x + W - 28, y + 5, color, false);

        if (wallView) {
            if (app.equals("home")) {
                center(g, client.world.isRaining() ? "Lluvia" : "Despejado", 24, color);
                return;
            }
            center(g, time, 40, color);
            if (!PhoneData.inbox.isEmpty())
                center(g, textRenderer.trimToWidth(PhoneData.inbox.get(0), W - 8), 155, color);
            return;
        }
        center(g, app, 16, color);
        switch (app) {
            case "Calculadora" -> center(g, result, 92, color);
            case "Notas" -> lines(g, notes(), 72, color);
            case "Mensajes" -> {
                center(g, result, 80, color);
                lines(g, PhoneData.inbox, 120, color);
            }
            case "Reloj" -> {
                long ms = watchTotal + (watchStart == 0 ? 0 : System.currentTimeMillis() - watchStart);
                center(g, String.format("%02d:%02d.%d", ms / 60000, ms / 1000 % 60, ms / 100 % 10), 60, color);
            }
            case "Clima" -> {
                center(g, client.world.isThundering() ? "Tormenta" : client.world.isRaining() ? "Lluvia" : "Despejado", 60, color);
                center(g, "Día " + (day / 24000 + 1), 76, color);
            }
            default -> Apps.render(this, g, app, color, x, y);
        }
    }

    void lines(DrawContext g, List<String> list, int top, int color) {
        for (int i = 0; i < list.size() && top + i * 11 < H - 36; i++)
            g.drawText(textRenderer, textRenderer.trimToWidth(list.get(i), W - 16), x + 8, y + top + i * 11, color, false);
    }
}

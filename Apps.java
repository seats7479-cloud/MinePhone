package com.minephone.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.*;

final class Apps {
    static final String[] STORE = {"Calculadora","Notas","Mensajes","Reloj","Clima","Contactos","Cámara","Galería","Internet","Music","Maps","Juego","Archivos"};
    private static final Map<String,Integer> PRICE = Map.of("Music", 3, "Maps", 5);
    private static final Map<String,String[]> WEB = Map.of(
        "inicio.mc", new String[]{"Portal MineWeb","Busca: aldea, nether,","end, recetas"},
        "aldea.mc", new String[]{"Aldea","Comercia con aldeanos","para ganar esmeraldas."},
        "nether.mc", new String[]{"Guía del Nether","Lleva oro puesto","cerca de los piglins."},
        "end.mc", new String[]{"El End","Destruye los cristales","antes que al dragón."},
        "recetas.mc", new String[]{"Recetas","MinePhone: 7 hierro,","cristal y redstone."});
    private static final float[] SONG = {.7f,.9f,1.05f,.9f,1.4f,1.05f,.9f,.8f};
    private static final Identifier PHOTO = Identifier.of("minephone", "photo");
    private static final int[] map = new int[3600];
    private static String page = "inicio.mc";
    private static int shot, photo, pw, ph, ticks, note = -1, alarm = -1;

    static List<String> installed() {
        String v = PhoneData.get("inst", "Calculadora,Notas,Mensajes,Reloj,Clima,Contactos,Cámara,Galería");
        return new ArrayList<>(Arrays.stream(v.split(",")).filter(a -> !a.isEmpty()).toList());
    }
    static int number(String key) {
        try { return Integer.parseInt(PhoneData.get(key, "0")); } catch (NumberFormatException e) { return 0; }
    }
    private static List<File> photos() {
        File[] f = new File(MinecraftClient.getInstance().runDirectory, "screenshots")
                .listFiles((d, n) -> n.startsWith("minephone_"));
        if (f == null) return new ArrayList<>();
        Arrays.sort(f, Comparator.comparing(File::getName).reversed());
        return new ArrayList<>(List.of(f));
    }
    private static void load() {
        List<File> l = photos();
        pw = 0;
        if (l.isEmpty()) return;
        photo = Math.floorMod(photo, l.size());
        try (InputStream in = Files.newInputStream(l.get(photo).toPath())) {
            NativeImage img = NativeImage.read(in);
            pw = img.getWidth(); ph = img.getHeight();
            MinecraftClient.getInstance().getTextureManager().registerTexture(PHOTO, new NativeImageBackedTexture(img));
        } catch (Exception e) { System.err.println("MinePhone: foto ilegible " + e); }
    }
    private static void visit(String url) {
        page = WEB.containsKey(url) ? url : WEB.containsKey(url + ".mc") ? url + ".mc" : "inicio.mc";
        PhoneData.set("history", page + " " + PhoneData.get("history", ""));
        if (PhoneData.get("history", "").length() > 200) PhoneData.set("history", page);
    }
    private static void scan() {
        var mc = MinecraftClient.getInstance();
        BlockPos p = mc.player.getBlockPos();
        for (int i = 0; i < 3600; i++) {
            int bx = p.getX() + i % 60 - 30, bz = p.getZ() + i / 60 - 30;
            BlockPos top = new BlockPos(bx, mc.world.getTopY(Heightmap.Type.WORLD_SURFACE, bx, bz) - 1, bz);
            map[i] = 0xFF000000 | mc.world.getBlockState(top).getMapColor(mc.world, top).color;
        }
    }

    static void init(PhoneScreen s, String app) {
        switch (app) {
            case "Tienda" -> {
                List<String> have = installed();
                for (int i = 0; i < STORE.length; i++) {
                    String a = STORE[i];
                    boolean owned = PhoneData.get("owned", "").contains(a);
                    int cost = owned ? 0 : PRICE.getOrDefault(a, 0);
                    s.button((have.contains(a) ? "✔ " : cost > 0 ? cost + "$ " : "+ ") + a, 6 + i % 2 * 65, 34 + i / 2 * 20, 63, () -> {
                        if (have.contains(a)) have.remove(a);
                        else {
                            if (number("coins") < cost) return;
                            if (cost > 0) {
                                PhoneData.set("coins", "" + (number("coins") - cost));
                                PhoneData.set("owned", PhoneData.get("owned", "") + a);
                            }
                            have.add(a);
                        }
                        PhoneData.set("inst", String.join(",", have));
                        s.refresh();
                    });
                }
            }
            case "Contactos" -> {
                int row = 0;
                for (var e : MinecraftClient.getInstance().getNetworkHandler().getPlayerList()) {
                    String n = e.getProfile().getName();
                    if (row < 7) s.button(n, 10, 34 + 20 * row++, 120, () -> s.message(n));
                }
            }
            case "Cámara" -> s.button("Hacer foto", 30, 90, 80, () -> { s.close(); shot = 3; });
            case "Galería" -> {
                load();
                s.button("<", 8, 150, 30, () -> { photo--; load(); });
                s.button(">", 102, 150, 30, () -> { photo++; load(); });
                s.button("Borrar", 45, 150, 50, () -> {
                    List<File> l = photos();
                    if (!l.isEmpty() && l.get(photo).delete()) load();
                });
            }
            case "Internet" -> {
                s.input(30, "Buscar (aldea, end...)");
                s.button("Ir", 10, 52, 30, () -> visit(s.text().trim().toLowerCase(Locale.ROOT)));
                s.button("Guardar ★", 42, 52, 56, () -> PhoneData.set("fav", page));
                s.button("★", 100, 52, 30, () -> visit(PhoneData.get("fav", "inicio.mc")));
            }
            case "Music" -> {
                s.button("Reproducir", 20, 60, 100, () -> note = 0);
                s.button("Parar", 20, 82, 100, () -> note = -1);
            }
            case "Maps" -> scan();
            case "Juego" -> {
                Random r = new Random();
                s.button("Creeper", 8 + r.nextInt(70), 60 + r.nextInt(110), 54, () -> {
                    PhoneData.set("coins", "" + (number("coins") + 1));
                    s.refresh();
                });
            }
            case "Reloj" -> s.button("Alarma: +1 hora", 20, 140, 100, () -> alarm = (alarm + 1) % 24);
            case "Avisos" -> s.button("Borrar avisos", 25, 170, 90, PhoneData.inbox::clear);
            default -> {}
        }
    }

    static void render(PhoneScreen s, DrawContext g, String app, int color, int x, int y) {
        switch (app) {
            case "Tienda" -> s.center(g, "Monedas: " + number("coins") + "$", 182, color);
            case "Galería" -> {
                if (pw == 0) s.center(g, "Sin fotos", 80, color);
                else g.drawTexture(PHOTO, x + 6, y + 50, 128, 72, 0, 0, pw, ph, pw, ph);
            }
            case "Internet" -> {
                s.lines(g, List.of(WEB.get(page)), 80, color);
                s.lines(g, List.of("Historial:", PhoneData.get("history", "")), 140, color);
            }
            case "Music" -> s.center(g, "Melodía del bloque", 40, color);
            case "Maps" -> {
                for (int i = 0; i < 3600; i++)
                    g.fill(x + 10 + i % 60 * 2, y + 36 + i / 60 * 2, x + 12 + i % 60 * 2, y + 38 + i / 60 * 2, map[i]);
                g.fill(x + 69, y + 95, x + 73, y + 99, 0xFFFF0000);
            }
            case "Juego" -> s.center(g, "Atrápalo: " + number("coins") + "$", 34, color);
            case "Archivos" -> {
                List<String> l = new ArrayList<>(List.of("minephone.properties"));
                photos().forEach(f -> l.add(f.length() / 1024 + " KB " + f.getName().substring(10)));
                s.lines(g, l, 34, color);
            }
            case "Avisos" -> s.lines(g, PhoneData.inbox, 34, color);
            default -> {}
        }
    }

    static void tick(MinecraftClient mc) {
        if (mc.player == null) return;
        if (shot > 0 && --shot == 0)
            ScreenshotRecorder.saveScreenshot(mc.runDirectory, "minephone_" + System.currentTimeMillis() + ".png",
                    mc.getFramebuffer(), t -> mc.execute(() -> mc.player.sendMessage(t, false)));
        ticks++;
        if (note >= 0 && ticks % 5 == 0) {
            mc.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_HARP.value(), 1f, SONG[note]);
            if (++note == SONG.length) note = 0;
        }
        if (alarm >= 0 && (mc.world.getTimeOfDay() / 1000 + 6) % 24 == alarm) {
            PhoneData.inbox.add(0, "Alarma de las " + alarm + ":00");
            mc.player.playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 1f, 1f);
            alarm = -1;
        }
    }
}

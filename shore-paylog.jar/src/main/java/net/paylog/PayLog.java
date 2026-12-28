package net.paylog;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class PayLog implements ClientModInitializer {
    public static final List<String[]> ENTRIES = new ArrayList<>(); // time, IN/OUT, name, amount
    public static KeyBinding KEY;

    // Names may start with "." (Bedrock players). Amounts look like $1,500 or 2.5M.
    private static final String NAME = "(?<name>\\.?[A-Za-z0-9_]{2,16})";
    private static final String AMT = "(?<amt>\\$?\\d[\\d,]*(?:\\.\\d+)?[kKmMbB]?)";
    private static final String RANK = "(?:\\[[^\\]]{1,20}\\] )?";

    private static final Pattern[] IN = {
        p(RANK + NAME + " (?:has )?(?:paid|payed|sent) you " + AMT),
        p("You (?:have )?(?:received|recieved) " + AMT + " from " + RANK + NAME),
        p(AMT + " (?:has been )?received from " + RANK + NAME)
    };
    private static final Pattern[] OUT = {
        p("You (?:have )?(?:paid|payed|sent) " + RANK + NAME + " " + AMT),
        p("You (?:have )?(?:paid|payed|sent) " + AMT + " to " + RANK + NAME),
        p(AMT + " (?:has been )?sent to " + RANK + NAME)
    };

    // Anchored to the start, so another player typing this in chat is not counted.
    private static Pattern p(String body) {
        return Pattern.compile("^(?:[^A-Za-z0-9$.\\[]{0,6}|\\[?(?:Economy|Eco|ShoreSMP)\\]? ?[»>:|]? )" + body + "(?![A-Za-z0-9_])", Pattern.CASE_INSENSITIVE);
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("shorepaylog.tsv");
    }

    @Override
    public void onInitializeClient() {
        try {
            if (Files.exists(file()))
                for (String line : Files.readAllLines(file(), StandardCharsets.UTF_8)) {
                    String[] e = line.split("\t");
                    if (e.length == 4) ENTRIES.add(e);
                }
        } catch (IOException ex) { System.err.println("PayLog load failed: " + ex); }

        KEY = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.shorepaylog.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_P, KeyBinding.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (KEY.wasPressed()) mc.setScreen(new PayScreen());
        });

        // GAME = server messages only, not signed player chat
        ClientReceiveMessageEvents.GAME.register((text, overlay) -> {
            if (overlay) return;
            ServerInfo s = MinecraftClient.getInstance().getCurrentServerEntry();
            if (s == null || !s.address.toLowerCase(Locale.ROOT).contains("shoresmp.net")) return;
            String msg = text.getString().replaceAll("§.", "").trim();
            if (!match(IN, "IN", msg)) match(OUT, "OUT", msg);
        });
    }

    private static boolean match(Pattern[] list, String dir, String msg) {
        for (Pattern pat : list) {
            Matcher m = pat.matcher(msg);
            if (!m.find()) continue;
            String[] e = { LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM HH:mm")),
                           dir, m.group("name"), m.group("amt") };
            ENTRIES.add(e);
            try {
                Files.writeString(file(), String.join("\t", e) + "\n", StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException ex) { System.err.println("PayLog save failed: " + ex); }
            return true;
        }
        return false;
    }
}

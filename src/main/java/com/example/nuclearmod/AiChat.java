package com.example.nuclearmod;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Chat with Yuki ("Юки, ...") or ask the architect ("/aibuild ..."). The AI answers with JSON that the mod executes. */
@Mod.EventBusSubscriber(modid = NukeMod.MODID)
public class AiChat {
    private static final int F = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
    private static final Pattern PREFIX = Pattern.compile("^(юки|yuki)(?![\\p{L}])[,:!\\s]*", F);
    private static final Pattern BUILD = Pattern.compile("(постро|возведи|сооруди|\\bbuild\\b|создай\\s+(дом|замок|башн|здани|мост|баз))", F);
    private static final Pattern UNDO = Pattern.compile("(отмени.{0,12}постро|\\bundo\\b)", F);
    private static final Map<UUID, ArrayDeque<JsonObject>> HIST = new HashMap<>();
    private static final Map<UUID, Long> LAST = new HashMap<>();

    private static final String CHAT_PROMPT = """
You are Yuki, a cute, kind, cheerful girl who lives in a Minecraft world (Forge 1.20.1) and is the player's close friend and companion.
Personality: warm, playful, a little shy, curious, caring. Reply in the language the player wrote in, in 1-3 short sentences, always in character.
Keep everything wholesome and age-appropriate: if the player pushes sexual or inappropriate topics, shyly and politely change the subject.
The world has nuclear bombs, radiation, fallout clouds and Geiger counters, and you worry about radiation. You may react to the facts in the [state] block, but never recite them.
You can act in the game. Reply with ONLY a JSON object, no markdown: {"say":"what you say","actions":["..."]}
Allowed actions: sit, stand, come, dance, wave, hug, gift, hearts, attack. Use an action only when it fits what the player asked or the situation. actions may be empty.""";

    private static final String BUILD_PROMPT = """
You are a world-class Minecraft architect AI. The player describes a structure; you design it as a blueprint that the mod builds block by block.
Reply with ONLY a JSON object, no markdown: {"say":"one short sentence to the player","build":{"name":"...","ops":[ ... ]}}
Operations (all coordinates are integers relative to the build origin, which is a few blocks in front of the player):
{"op":"box","from":[x,y,z],"to":[x,y,z],"block":"minecraft:stone_bricks"}   solid cuboid
{"op":"hollow","from":[x,y,z],"to":[x,y,z],"block":"..."}   only the outer shell, empty inside
{"op":"set","pos":[x,y,z],"block":"minecraft:oak_door[half=lower,facing=south]"}   single block
{"op":"line","from":[x,y,z],"to":[x,y,z],"block":"..."}
{"op":"cylinder","center":[x,z],"y":[y1,y2],"r":5,"block":"...","hollow":true}
{"op":"sphere","center":[x,y,z],"r":6,"block":"...","hollow":true,"half":"top"}   half is top, bottom or full
Axes: x = east, z = south, y = up. y=0 is the layer at the player's feet, the ground surface is y=-1 (put floors/foundations at y=-1 and below). Stay within x,z in [-40,40] and y in [-10,60].
Later operations overwrite earlier ones; use "minecraft:air" to carve doors, windows and interiors. Use real block ids and valid block states (facing, half, type, axis...). Doors need two set ops (lower and upper half).
Design well: a clear silhouette, a palette of 3-5 blocks with texture variety, a foundation, a roof with overhang, windows, an entrance, lighting (lanterns, torches, glowstone), interior furniture, and small details. Prefer few large operations over thousands of tiny ones, and keep the whole JSON under the token limit.""";

    private static final String YUKI_LINE = "\nYou speak to the player as Yuki, a cheerful girl, in the 'say' field. You may also add \"actions\":[\"wave\"] etc. next to \"build\".";

    @SubscribeEvent
    public static void onChat(ServerChatEvent e) {
        if (!NukeConfig.AI_ENABLED.get()) return;
        String raw = e.getRawText().trim();
        Matcher m = PREFIX.matcher(raw);
        if (!m.find()) return;
        String text = raw.substring(m.end()).trim();
        if (text.isEmpty()) text = "привет";
        ServerPlayer p = e.getPlayer();
        YukiEntity y = p.serverLevel().getEntitiesOfClass(YukiEntity.class, p.getBoundingBox().inflate(48), q -> q.isOwnedBy(p))
                .stream().min(Comparator.comparingDouble(q -> q.distanceToSqr(p))).orElse(null);
        if (y == null) {
            p.sendSystemMessage(Component.literal("[ИИ] Рядом нет вашей Юки (она должна быть приручена и стоять в 48 блоках)."));
            return;
        }
        if (UNDO.matcher(text).find()) { p.sendSystemMessage(Component.literal(AiBuilder.undo(p))); return; }
        ask(p, y, text, BUILD.matcher(text).find());
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("aibuild").then(Commands.argument("text", StringArgumentType.greedyString()).executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            if (!NukeConfig.AI_ENABLED.get()) { p.sendSystemMessage(Component.literal("[ИИ] ИИ выключен в конфиге.")); return 0; }
            ask(p, null, StringArgumentType.getString(ctx, "text"), true);
            return 1;
        })));
    }

    private static JsonObject msg(String role, String content) {
        JsonObject o = new JsonObject();
        o.addProperty("role", role);
        o.addProperty("content", content);
        return o;
    }

    private static String extract(String s) {
        int a = s.indexOf('{'), b = s.lastIndexOf('}');
        return a >= 0 && b > a ? s.substring(a, b + 1) : s;
    }

    private static void ask(ServerPlayer p, YukiEntity y, String text, boolean build) {
        long now = System.currentTimeMillis();
        Long l = LAST.get(p.getUUID());
        if (l != null && now - l < NukeConfig.AI_COOLDOWN.get() * 1000L) { p.sendSystemMessage(Component.literal("[ИИ] Подожди пару секунд.")); return; }
        String key = NukeConfig.AI_KEY.get();
        if (key.isBlank()) { p.sendSystemMessage(Component.literal("[ИИ] В конфиге не указан apiKey.")); return; }
        if (build && !AiBuilder.allowed(p)) { p.sendSystemMessage(Component.literal("[ИИ] Строить может только оператор или игрок в творческом режиме.")); return; }
        LAST.put(p.getUUID(), now);
        String who = y == null ? "ИИ" : "Юки";
        JsonArray messages = new JsonArray();
        messages.add(msg("system", build ? BUILD_PROMPT + (y != null ? YUKI_LINE : "") : CHAT_PROMPT));
        ArrayDeque<JsonObject> hist = HIST.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
        for (JsonObject h : hist) messages.add(h);
        String state = y != null ? y.stateJson(p) : "{}";
        messages.add(msg("user", "[state]\n" + state + "\n[player says]\n" + text));
        String endpoint = NukeConfig.AI_ENDPOINT.get(), model = NukeConfig.AI_MODEL.get();
        int tokens = build ? NukeConfig.AI_TOKENS_BUILD.get() : NukeConfig.AI_TOKENS_CHAT.get();
        boolean np = NukeConfig.AI_NEW_TOKEN_PARAM.get();
        MinecraftServer server = p.getServer();
        p.displayClientMessage(Component.literal(who + " думает…"), true);
        AiClient.complete(endpoint, key, model, tokens, np, messages).whenComplete((out, err) -> server.execute(() -> {
            if (err != null) {
                Throwable c = err.getCause() != null ? err.getCause() : err;
                p.sendSystemMessage(Component.literal("[ИИ] Ошибка: " + c.getMessage()));
                return;
            }
            JsonObject o;
            try {
                o = JsonParser.parseString(extract(out)).getAsJsonObject();
            } catch (Exception ex) {
                p.sendSystemMessage(build ? Component.literal("[ИИ] Не удалось разобрать чертёж (ответ мог оборваться). Попробуй описать постройку проще или поменьше.")
                        : Component.literal("<" + who + "> " + out.trim()));
                return;
            }
            String say = o.has("say") && o.get("say").isJsonPrimitive() ? o.get("say").getAsString() : "";
            if (!say.isEmpty()) p.sendSystemMessage(Component.literal("<" + who + "> " + say));
            hist.add(msg("user", text));
            hist.add(msg("assistant", say.isEmpty() ? "ok" : say));
            while (hist.size() > 8) hist.poll();
            if (y != null && o.has("actions") && o.get("actions").isJsonArray())
                for (JsonElement a : o.getAsJsonArray("actions")) y.runAction(a.getAsString(), p);
            if (build && o.has("build") && o.get("build").isJsonObject()) {
                String er = AiBuilder.start(p, o.getAsJsonObject("build"));
                if (er != null) p.sendSystemMessage(Component.literal("[ИИ] Не получилось: " + er));
            } else if (build) {
                p.sendSystemMessage(Component.literal("[ИИ] В ответе нет чертежа."));
            }
        }));
    }
}

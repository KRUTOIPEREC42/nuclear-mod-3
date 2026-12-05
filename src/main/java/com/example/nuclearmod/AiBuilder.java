package com.example.nuclearmod;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Turns an AI-written blueprint (JSON) into blocks, a few hundred per tick, with undo. */
@Mod.EventBusSubscriber(modid = NukeMod.MODID)
public class AiBuilder {
    private static final Set<String> BAN = Set.of("minecraft:bedrock", "minecraft:barrier", "minecraft:command_block",
            "minecraft:chain_command_block", "minecraft:repeating_command_block", "minecraft:structure_block",
            "minecraft:structure_void", "minecraft:jigsaw", "minecraft:end_portal", "minecraft:end_portal_frame",
            "minecraft:end_gateway", "minecraft:nether_portal", "minecraft:spawner");

    static class Job {
        final ServerLevel level;
        final UUID owner;
        final List<BlockPos> pos;
        final List<BlockState> st;
        final List<BlockState> old = new ArrayList<>();
        final boolean undo;
        int i = 0;
        Job(ServerLevel level, UUID owner, List<BlockPos> pos, List<BlockState> st, boolean undo) {
            this.level = level; this.owner = owner; this.pos = pos; this.st = st; this.undo = undo;
        }
    }

    static final List<Job> JOBS = new ArrayList<>();
    static final Map<UUID, Job> LAST = new HashMap<>();

    public static boolean allowed(ServerPlayer p) {
        return !NukeConfig.AI_BUILD_RESTRICT.get() || p.isCreative() || p.hasPermissions(2);
    }

    private static BlockState parse(String id) throws Exception {
        String base = id.contains("[") ? id.substring(0, id.indexOf('[')) : id;
        if (!base.contains(":")) { base = "minecraft:" + base; id = "minecraft:" + id; }
        if (BAN.contains(base)) throw new IllegalArgumentException("запрещённый блок " + base);
        return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), id, false).blockState();
    }

    private static int[] arr(JsonObject o, String k, int n) {
        JsonArray a = o.getAsJsonArray(k);
        if (a == null || a.size() < n) throw new IllegalArgumentException("нет поля " + k);
        int[] r = new int[n];
        for (int i = 0; i < n; i++) r[i] = a.get(i).getAsInt();
        return r;
    }

    private static void put(Map<BlockPos, BlockState> map, BlockPos o, int x, int y, int z, BlockState s, long[] work) {
        if (Math.abs(x) > 48 || Math.abs(z) > 48 || y < -12 || y > 80) throw new IllegalArgumentException("координаты вне допустимой области");
        if (++work[0] > 3_000_000) throw new IllegalArgumentException("слишком большая работа");
        map.put(o.offset(x, y, z), s);
    }

    /** Returns an error text, or null if the build was started. */
    public static String start(ServerPlayer p, JsonObject b) {
        ServerLevel level = p.serverLevel();
        BlockPos o = p.blockPosition().relative(p.getDirection(), 4);
        Map<BlockPos, BlockState> map = new LinkedHashMap<>();
        int max = NukeConfig.AI_MAX_BLOCKS.get();
        long[] work = {0};
        JsonArray ops = b.getAsJsonArray("ops");
        if (ops == null || ops.size() == 0) return "в чертеже нет операций";
        if (ops.size() > 800) return "в чертеже слишком много операций";
        try {
            for (JsonElement el : ops) {
                JsonObject op = el.getAsJsonObject();
                String t = op.get("op").getAsString();
                BlockState s = parse(op.get("block").getAsString());
                switch (t) {
                    case "set" -> { int[] a = arr(op, "pos", 3); put(map, o, a[0], a[1], a[2], s, work); }
                    case "box", "hollow" -> {
                        int[] a = arr(op, "from", 3), c = arr(op, "to", 3);
                        int x1 = Math.min(a[0], c[0]), x2 = Math.max(a[0], c[0]), y1 = Math.min(a[1], c[1]), y2 = Math.max(a[1], c[1]), z1 = Math.min(a[2], c[2]), z2 = Math.max(a[2], c[2]);
                        for (int x = x1; x <= x2; x++) for (int y = y1; y <= y2; y++) for (int z = z1; z <= z2; z++) {
                            if (t.equals("hollow") && x > x1 && x < x2 && y > y1 && y < y2 && z > z1 && z < z2) continue;
                            put(map, o, x, y, z, s, work);
                        }
                    }
                    case "line" -> {
                        int[] a = arr(op, "from", 3), c = arr(op, "to", 3);
                        int n = Math.max(1, Math.max(Math.abs(c[0] - a[0]), Math.max(Math.abs(c[1] - a[1]), Math.abs(c[2] - a[2]))));
                        for (int i = 0; i <= n; i++)
                            put(map, o, Math.round(a[0] + (c[0] - a[0]) * (float) i / n), Math.round(a[1] + (c[1] - a[1]) * (float) i / n), Math.round(a[2] + (c[2] - a[2]) * (float) i / n), s, work);
                    }
                    case "cylinder" -> {
                        int[] c = arr(op, "center", 2), yy = arr(op, "y", 2);
                        int r = op.get("r").getAsInt();
                        boolean hollow = op.has("hollow") && op.get("hollow").getAsBoolean();
                        for (int x = c[0] - r; x <= c[0] + r; x++) for (int z = c[1] - r; z <= c[1] + r; z++) {
                            double d = Math.hypot(x - c[0], z - c[1]);
                            if (d > r + 0.4 || (hollow && d < r - 0.6)) continue;
                            for (int y = Math.min(yy[0], yy[1]); y <= Math.max(yy[0], yy[1]); y++) put(map, o, x, y, z, s, work);
                        }
                    }
                    case "sphere" -> {
                        int[] c = arr(op, "center", 3);
                        int r = op.get("r").getAsInt();
                        boolean hollow = op.has("hollow") && op.get("hollow").getAsBoolean();
                        String half = op.has("half") ? op.get("half").getAsString() : "full";
                        for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) for (int dz = -r; dz <= r; dz++) {
                            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                            if (d > r + 0.4 || (hollow && d < r - 1.1)) continue;
                            if ((half.equals("top") && dy < 0) || (half.equals("bottom") && dy > 0)) continue;
                            put(map, o, c[0] + dx, c[1] + dy, c[2] + dz, s, work);
                        }
                    }
                    default -> throw new IllegalArgumentException("неизвестная операция " + t);
                }
                if (map.size() > max) return "постройка слишком большая (лимит " + max + " блоков)";
            }
        } catch (Exception ex) {
            return "ошибка в чертеже: " + ex.getMessage();
        }
        Job job = new Job(level, p.getUUID(), new ArrayList<>(map.keySet()), new ArrayList<>(map.values()), false);
        JOBS.add(job);
        LAST.put(p.getUUID(), job);
        p.sendSystemMessage(Component.literal("[ИИ] Строю: " + map.size() + " блоков. Отменить: «юки, отмени постройку»."));
        return null;
    }

    public static String undo(ServerPlayer p) {
        Job last = LAST.remove(p.getUUID());
        if (last == null) return "[ИИ] Нечего отменять.";
        List<BlockPos> pos = new ArrayList<>();
        List<BlockState> st = new ArrayList<>();
        for (int i = last.i - 1; i >= 0; i--) {
            if (last.old.get(i) == null) continue;
            pos.add(last.pos.get(i));
            st.add(last.old.get(i));
        }
        JOBS.remove(last);
        JOBS.add(new Job(last.level, p.getUUID(), pos, st, true));
        return "[ИИ] Возвращаю всё как было (" + pos.size() + " блоков).";
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || JOBS.isEmpty()) return;
        int per = NukeConfig.AI_BLOCKS_PER_TICK.get();
        Iterator<Job> it = JOBS.iterator();
        while (it.hasNext()) {
            Job j = it.next();
            for (int n = 0; n < per && j.i < j.pos.size(); n++, j.i++) {
                BlockPos p = j.pos.get(j.i);
                if (!j.level.isInWorldBounds(p) || !j.level.hasChunkAt(p)) { j.old.add(null); continue; }
                j.old.add(j.level.getBlockState(p));
                j.level.setBlock(p, j.st.get(j.i), 3);
            }
            if (j.i >= j.pos.size()) {
                it.remove();
                ServerPlayer pl = j.level.getServer().getPlayerList().getPlayer(j.owner);
                if (pl != null) pl.sendSystemMessage(Component.literal(j.undo ? "[ИИ] Готово, всё возвращено." : "[ИИ] Постройка готова!"));
            }
        }
    }
}

package com.example.nuclearmod;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Radiation zones and drifting clouds. Saved with the world, so they survive restarts. */
public class NukeData extends SavedData {
    public static class Zone {
        public final double x, z;
        public final int R;
        public final long start;
        public Zone(double x, double z, int R, long start) { this.x = x; this.z = z; this.R = R; this.start = start; }
    }

    public static class Cloud {
        public double x, z, wx, wz;
        public final int R;
        public final long start;
        public Cloud(double x, double z, double wx, double wz, int R, long start) {
            this.x = x; this.z = z; this.wx = wx; this.wz = wz; this.R = R; this.start = start;
        }
    }

    public final List<Zone> zones = new ArrayList<>();
    public final List<Cloud> clouds = new ArrayList<>();

    public static NukeData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(NukeData::load, NukeData::new, "nuclearmod_data");
    }

    public static NukeData load(CompoundTag t) {
        NukeData d = new NukeData();
        for (Tag x : t.getList("zones", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            d.zones.add(new Zone(c.getDouble("x"), c.getDouble("z"), c.getInt("r"), c.getLong("s")));
        }
        for (Tag x : t.getList("clouds", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            d.clouds.add(new Cloud(c.getDouble("x"), c.getDouble("z"), c.getDouble("wx"), c.getDouble("wz"), c.getInt("r"), c.getLong("s")));
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        ListTag zl = new ListTag();
        for (Zone z : zones) {
            CompoundTag c = new CompoundTag();
            c.putDouble("x", z.x); c.putDouble("z", z.z); c.putInt("r", z.R); c.putLong("s", z.start);
            zl.add(c);
        }
        t.put("zones", zl);
        ListTag cl = new ListTag();
        for (Cloud k : clouds) {
            CompoundTag c = new CompoundTag();
            c.putDouble("x", k.x); c.putDouble("z", k.z); c.putDouble("wx", k.wx); c.putDouble("wz", k.wz);
            c.putInt("r", k.R); c.putLong("s", k.start);
            cl.add(c);
        }
        t.put("clouds", cl);
        return t;
    }
}

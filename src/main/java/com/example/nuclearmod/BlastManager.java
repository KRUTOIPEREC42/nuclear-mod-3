package com.example.nuclearmod;

import com.mojang.brigadier.CommandDispatcher;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NukeMod.MODID)
public class BlastManager {
    static final List<Blast> ACTIVE = new ArrayList<>();

    public static void start(ServerLevel level, BlockPos pos, int radius) {
        ACTIVE.add(new Blast(level, pos, radius));
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.level.isClientSide || !(e.level instanceof ServerLevel sl)) return;
        Iterator<Blast> it = ACTIVE.iterator();
        while (it.hasNext()) {
            Blast b = it.next();
            if (b.level == sl && b.tick()) it.remove();
        }
        CloudManager.tick(sl);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        ACTIVE.clear();
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        CommandDispatcher<CommandSourceStack> d = e.getDispatcher();
        d.register(Commands.literal("nuke").requires(s -> s.hasPermission(2))
                .executes(ctx -> run(ctx.getSource(), 1))
                .then(Commands.literal("small").executes(ctx -> run(ctx.getSource(), 0)))
                .then(Commands.literal("tsar").executes(ctx -> run(ctx.getSource(), 2))));
    }

    private static int run(CommandSourceStack s, int tier) {
        start(s.getLevel(), BlockPos.containing(s.getPosition()), NukeConfig.radiusFor(tier));
        return 1;
    }

    /** Radiation level at a point: zones, the cloud and nearby radioactive soil. */
    public static double radiationAt(Level level, Vec3 pos) {
        double sum = 0;
        if (level instanceof ServerLevel sl) sum += CloudManager.intensity(sl, pos);
        BlockPos c = BlockPos.containing(pos);
        int soil = 0;
        for (int x = -2; x <= 2; x++)
            for (int y = -1; y <= 1; y++)
                for (int z = -2; z <= 2; z++)
                    if (level.getBlockState(c.offset(x, y, z)).is(ModBlocks.RADIOACTIVE_SOIL.get())) soil++;
        return sum + Math.min(3.0, soil * 0.25);
    }
}

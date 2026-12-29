package killfx;

import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public class KillFx implements ModInitializer {
    // PUT YOUR MINECRAFT USERNAME HERE. Empty = works for everyone.
    static final String OWNER = "DerpDurpHere";
    // true = only player kills, false = mobs too
    static final boolean PLAYERS_ONLY = false;

    private record Task(int at, String cmd) {}
    private static final List<Task> TASKS = new ArrayList<>();
    private static final Random RANDOM = new Random();
    private static int tick, nextId;

    @Override
    public void onInitialize() {
        ServerLivingEntityEvents.AFTER_DEATH.register((victim, source) -> {
            if (!(source.getEntity() instanceof ServerPlayer killer) || killer == victim) return;
            if (!OWNER.isEmpty() && !killer.getScoreboardName().equalsIgnoreCase(OWNER)) return;
            if (PLAYERS_ONLY && !(victim instanceof ServerPlayer)) return;
            String dim = victim.level().dimension().identifier().toString();
            new Fx(dim, victim.getX(), victim.getY(), victim.getZ()).play(RANDOM.nextInt(5));
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            tick++;
            List<Task> due = new ArrayList<>();
            TASKS.removeIf(t -> {
                if (t.at() > tick) return false;
                due.add(t);
                return true;
            });
            due.forEach(t -> run(server, t.cmd()));
        });
    }

    private static void run(MinecraftServer server, String cmd) {
        server.getCommands().performPrefixedCommand(
            server.createCommandSourceStack().withSuppressedOutput(), cmd);
    }

    private static class Fx {
        final String dim;
        final double x, y, z;
        final String tag = "killfx_" + (nextId++);

        Fx(String dim, double x, double y, double z) {
            this.dim = dim; this.x = x; this.y = y; this.z = z;
        }

        void at(int delay, String cmd) {
            TASKS.add(new Task(tick + delay, "execute in " + dim + " run " + cmd));
        }

        String pos(double dx, double dy, double dz) {
            return String.format(Locale.ROOT, "%.3f %.3f %.3f", x + dx, y + dy, z + dz);
        }

        void sound(int delay, String name, double pitch) {
            at(delay, "playsound minecraft:" + name + " master @a " + pos(0, 1, 0) + " 1 " + pitch);
        }

        void particle(int delay, String type, double dy, double spread, int count) {
            at(delay, "particle " + type + " " + pos(0, dy, 0) + " " + spread + " " + spread + " "
                + spread + " 0.1 " + count + " force");
        }

        // Transformation that spins around the model's centre (Z axis)
        String transform(double sx, double sy, double sz, double angle, boolean block) {
            double tx = 0, ty = 0, tz = 0;
            if (block) {
                double c = Math.cos(angle), s = Math.sin(angle);
                tx = -(c * sx / 2 - s * sy / 2);
                ty = -(s * sx / 2 + c * sy / 2);
                tz = -sz / 2;
            }
            return String.format(Locale.ROOT,
                "transformation:{translation:[%.3ff,%.3ff,%.3ff],scale:[%.3ff,%.3ff,%.3ff],"
                + "left_rotation:{axis:[0f,0f,1f],angle:%.3ff},right_rotation:[0f,0f,0f,1f]}",
                tx, ty, tz, sx, sy, sz, angle);
        }

        void block(int delay, String part, String id, double dx, double dy, double dz,
                   double sx, double sy, double sz) {
            at(delay, "summon block_display " + pos(dx, dy, dz) + " {Tags:[\"killfx\",\"" + tag
                + "\",\"" + tag + part + "\"],teleport_duration:5,block_state:{Name:\"minecraft:" + id
                + "\"}," + transform(sx, sy, sz, 0, true) + "}");
        }

        void item(int delay, String part, String id, double dy, double size) {
            at(delay, "summon item_display " + pos(0, dy, 0) + " {Tags:[\"killfx\",\"" + tag
                + "\",\"" + tag + part + "\"],teleport_duration:10,billboard:\"vertical\",item:{id:\"minecraft:"
                + id + "\"}," + transform(size, size, size, 0, false) + "}");
        }

        void animate(int delay, String part, int ticks, double sx, double sy, double sz,
                     double angle, boolean block) {
            at(delay, "data merge entity @e[tag=" + tag + part + ",limit=1] {start_interpolation:0,"
                + "interpolation_duration:" + ticks + "," + transform(sx, sy, sz, angle, block) + "}");
        }

        void move(int delay, String part, double dx, double dy, double dz) {
            at(delay, "tp @e[tag=" + tag + part + "] " + pos(dx, dy, dz));
        }

        void play(int which) {
            switch (which) {
                case 0 -> washingMachine();
                case 1 -> skullSaw();
                case 2 -> anvil();
                case 3 -> ufo();
                default -> blackHole();
            }
            at(80, "kill @e[tag=" + tag + "]");
        }

        void washingMachine() {
            block(1, "body", "iron_block", 0, 1, 0.4, 1.8, 1.8, 0.8);
            block(1, "door", "light_blue_stained_glass", 0, 1, -0.05, 1.1, 1.1, 0.1);
            item(1, "head", "player_head", 1, 0.7);
            for (int i = 0; i < 12; i++) {
                int t = 5 + i * 5;
                animate(t, "door", 5, 1.1, 1.1, 0.1, (i + 1) * 1.5, true);
                animate(t, "head", 5, 0.7, 0.7, 0.7, (i + 1) * 2.0, false);
                particle(t, "bubble_pop", 1, 0.4, 20);
                particle(t, "splash", 1.9, 0.5, 15);
                sound(t, "entity.player.swim", 1.4);
            }
            sound(68, "block.note_block.bell", 2.0);
            particle(68, "cloud", 1, 0.6, 30);
        }

        void skullSaw() {
            item(1, "skull", "skeleton_skull", 1.2, 1.4);
            block(1, "saw", "iron_block", -3, 1.2, 0, 1.6, 1.6, 0.1);
            block(1, "saw2", "iron_block", -3, 1.2, 0, 1.6, 1.6, 0.12);
            for (int i = 0; i < 15; i++) {
                int t = 3 + i * 3;
                animate(t, "saw", 3, 1.6, 1.6, 0.1, (i + 1) * 1.2, true);
                animate(t, "saw2", 3, 1.6, 1.6, 0.12, (i + 1) * 1.2 + 0.785, true);
                move(t, "saw", -3 + i * 0.4, 1.2, 0);
                move(t, "saw2", -3 + i * 0.4, 1.2, 0);
                sound(t, "block.grindstone.use", 1.8);
                if (i > 3) particle(t, "block{block_state:\"minecraft:bone_block\"}", 1.2, 0.3, 25);
            }
            at(27, "kill @e[tag=" + tag + "skull]");
            particle(27, "block{block_state:\"minecraft:redstone_block\"}", 1.2, 0.4, 150);
            sound(27, "entity.skeleton.death", 0.7);
        }

        void anvil() {
            item(1, "head", "player_head", 0.5, 0.9);
            block(1, "anvil", "anvil", 0, 6, 0, 2, 2, 2);
            move(12, "anvil", 0, 1, 0);
            animate(17, "head", 2, 1.6, 0.1, 1.6, 0, false);
            sound(17, "block.anvil.land", 0.6);
            particle(17, "block{block_state:\"minecraft:redstone_block\"}", 0.3, 0.8, 150);
            particle(17, "explosion", 0.3, 0.3, 3);
        }

        void ufo() {
            item(1, "head", "player_head", 1, 0.8);
            block(1, "disc", "iron_block", 0, 6, 0, 3, 0.4, 3);
            block(1, "dome", "lime_stained_glass", 0, 6.4, 0, 1.4, 0.7, 1.4);
            sound(5, "block.beacon.activate", 1.5);
            for (int i = 0; i < 10; i++) particle(8 + i * 4, "end_rod", 3, 0.4, 30);
            move(10, "head", 0, 3, 0);
            move(22, "head", 0, 5.8, 0);
            at(34, "kill @e[tag=" + tag + "head]");
            move(45, "disc", 8, 14, 0);
            move(45, "dome", 8, 14.4, 0);
            sound(45, "entity.enderman.teleport", 0.6);
        }

        void blackHole() {
            item(1, "head", "player_head", 1, 0.9);
            block(1, "hole", "black_concrete", 0, 2.5, 0, 0.1, 0.1, 0.1);
            sound(3, "block.portal.trigger", 1.6);
            animate(3, "hole", 20, 1.3, 1.3, 1.3, 3.14, true);
            for (int i = 0; i < 12; i++) particle(5 + i * 4, "portal", 2.5, 0.5, 60);
            move(22, "head", 0, 2.5, 0);
            animate(22, "head", 20, 0.01, 0.01, 0.01, 12, false);
            animate(48, "hole", 8, 0.01, 0.01, 0.01, 6, true);
            particle(56, "explosion_emitter", 2.5, 0, 1);
            sound(56, "entity.generic.explode", 1.2);
        }
    }
}

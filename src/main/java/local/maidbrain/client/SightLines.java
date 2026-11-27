package local.maidbrain.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import local.maidbrain.net.Payloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalDouble;

/**
 * The ray visualiser (0.18.0, {@code /maidbrain sight show}): a watched maid's last glance drawn in the world, over
 * everything: the lines from her eyes (green where they got through, red where something stopped them), the blocks she
 * saw outlined in their kind's colour (bright: seen; dim: only noticed at the side), the ones she turned away faintly
 * (grey: out of view; blue: too far; purple: too dark; red: hidden; white: left for her next glance; black-red: seen
 * gone; 0.18.1: a fainter kind colour for blocks seen lately and not looked at again), and the edges of her field of view (cyan: its centre, where she tells what she sees; teal: its side).
 * 0.20.0: the creatures in the glance, as their boxes (light cyan: made out; yellow: only noticed; fainter cyan: seen a
 * moment ago and not looked at again; red: hidden; blue: too far or too dark; white: left for her next glance).
 */
public final class SightLines {
    private SightLines() {}

    private record Shown(Payloads.SightView view, long at) {}

    /** Per maid (entity id): her last glance and when it came (client game time). */
    private static final Map<Integer, Shown> VIEWS = new HashMap<>();
    /** A glance stays drawn this long without a newer one (ticks). */
    static final int KEEP = 60;

    public static void onView(Payloads.SightView v) {
        Minecraft mc = Minecraft.getInstance();
        if (v.status().length == 0 && v.rayOk().length == 0 && v.range() <= 0) VIEWS.remove(v.maid()); // hidden
        else VIEWS.put(v.maid(), new Shown(v, mc.level == null ? 0 : mc.level.getGameTime()));
    }

    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        VIEWS.clear();
    }

    /** The first shown glance's lines, blocks and blocks seen (the client test). */
    public static int[] counts() {
        if (VIEWS.isEmpty()) return new int[3];
        Payloads.SightView v = VIEWS.values().iterator().next().view();
        int seen = 0;
        for (byte b : v.status()) if (b == SEEN) seen++;
        return new int[]{v.rayOk().length, v.status().length, seen};
    }

    /** The maids shown now (the client test). */
    public static int shown() {
        return VIEWS.size();
    }

    private static final class Types extends RenderType {
        private Types(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
            super(name, format, mode, size, crumbling, sort, setup, clear);
        }

        static final RenderType THROUGH = create("maidbrain_sight_through", DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES, 1 << 16, false, false,
                CompositeState.builder()
                        .setShaderState(RENDERTYPE_LINES_SHADER)
                        .setLineState(new LineStateShard(OptionalDouble.of(2.0)))
                        .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setOutputState(ITEM_ENTITY_TARGET)
                        .setWriteMaskState(COLOR_WRITE)
                        .setCullState(NO_CULL)
                        .setDepthTestState(NO_DEPTH_TEST)
                        .createCompositeState(false));
    }

    /** The kinds' colours, by {@code Noticeable.Kind} ordinal. */
    static final int[] KIND = {
            0xC08040, // container
            0xFF9933, // workstation
            0xFF80C0, // bed
            0xB080FF, // seat
            0x9AA8FF, // door
            0x55DD55, // crop
            0xFFE14D, // light
            0xFF3B2E, // fire
            0x8FA6B8, // machine
            0xE040E0, // infection
            0xFF1A1A, // explosive
            0x9D4DFF, // portal
            0xF2F2F2, // sign
            0xA01010, // spawner
            0x40C0B0, // landmark
            0x40E0FF, // ore
            0xF5F0A0, // glow
            0xFF6A00, // thruster
            0xA0FF30, // hazard
            0xFFD000, // warning
    };
    // BlockSight.Status ordinals
    private static final int SEEN = 0, SIDE = 1, FAR = 2, DARK = 3, OUT = 4, HIDDEN = 5, BUDGET = 6, GONE = 7, RECENT = 8;

    private static double camX, camY, camZ;

    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || VIEWS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long now = mc.level.getGameTime();
        VIEWS.values().removeIf(s -> now - s.at() > KEEP || now < s.at());
        if (VIEWS.isEmpty()) return;
        Vec3 cam = event.getCamera().getPosition();
        camX = cam.x;
        camY = cam.y;
        camZ = cam.z;
        PoseStack.Pose pose = event.getPoseStack().last();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer c = buffers.getBuffer(Types.THROUGH);
        for (Shown s : VIEWS.values()) draw(c, pose, s.view());
        buffers.endBatch(Types.THROUGH);
    }

    private static void draw(VertexConsumer c, PoseStack.Pose pose, Payloads.SightView v) {
        double ex = v.ex(), ey = v.ey(), ez = v.ez();
        // her field of view: the centre's and the side's edges, left, right, up and down, 6 blocks long
        for (float half : new float[]{v.centre(), v.side()}) {
            int rgb = half == v.centre() ? 0x33E6FF : 0x2A9D8F;
            for (float[] d : new float[][]{{v.yaw() - half, v.pitch()}, {v.yaw() + half, v.pitch()}, {v.yaw(), v.pitch() - Math.min(half, 89)},
                    {v.yaw(), v.pitch() + Math.min(half, 89)}}) {
                if (half > 179) continue;
                Vec3 dir = Vec3.directionFromRotation(d[1], d[0]).scale(6);
                line(c, pose, ex, ey, ez, ex + dir.x, ey + dir.y, ez + dir.z, rgb, 200);
            }
        }
        Vec3 ahead = Vec3.directionFromRotation(v.pitch(), v.yaw()).scale(2);
        line(c, pose, ex, ey, ez, ex + ahead.x, ey + ahead.y, ez + ahead.z, 0xFFFFFF, 255);
        // the lines
        for (int i = 0; i < v.rayOk().length; i++) {
            boolean ok = v.rayOk()[i] != 0;
            line(c, pose, ex, ey, ez, v.rays()[i * 3], v.rays()[i * 3 + 1], v.rays()[i * 3 + 2], ok ? 0x33DD55 : 0xFF3333, ok ? 200 : 150);
        }
        // the blocks
        for (int i = 0; i < v.status().length; i++) {
            int st = v.status()[i], k = v.kind()[i];
            int kind = k >= 0 && k < KIND.length ? KIND[k] : 0xFFFFFF;
            int rgb, alpha;
            double inset;
            switch (st) {
                case SEEN -> { rgb = kind; alpha = 255; inset = -0.01; }
                case SIDE -> { rgb = kind; alpha = 130; inset = 0.06; }
                case FAR -> { rgb = 0x4D7AFF; alpha = 70; inset = 0.15; }
                case DARK -> { rgb = 0x9040C0; alpha = 90; inset = 0.15; }
                case OUT -> { rgb = 0x808080; alpha = 45; inset = 0.2; }
                case HIDDEN -> { rgb = 0xFF3333; alpha = 170; inset = 0.1; }
                case BUDGET -> { rgb = 0xFFFFFF; alpha = 90; inset = 0.12; }
                case GONE -> { rgb = 0x801010; alpha = 220; inset = 0.0; }
                case RECENT -> { rgb = kind; alpha = 150; inset = 0.03; }
                default -> { rgb = 0xFFFFFF; alpha = 60; inset = 0.2; }
            }
            box(c, pose, v.bx()[i] + inset, v.by()[i] + inset, v.bz()[i] + inset, v.bx()[i] + 1 - inset, v.by()[i] + 1 - inset, v.bz()[i] + 1 - inset, rgb, alpha);
        }
        // 0.20.0: the creatures (Sight.Status: MADE_OUT, NOTICED, FAR, HIDDEN, RECENT, BUDGET)
        float[] cb = v.cbox();
        for (int i = 0; i < v.cstatus().length; i++) {
            int rgb, alpha;
            switch (v.cstatus()[i]) {
                case 0 -> { rgb = 0x80FFFF; alpha = 255; }
                case 1 -> { rgb = 0xFFE066; alpha = 200; }
                case 2 -> { rgb = 0x4D7AFF; alpha = 90; }
                case 3 -> { rgb = 0xFF3333; alpha = 170; }
                case 4 -> { rgb = 0x80FFFF; alpha = 120; }
                default -> { rgb = 0xFFFFFF; alpha = 90; }
            }
            box(c, pose, cb[i * 6], cb[i * 6 + 1], cb[i * 6 + 2], cb[i * 6 + 3], cb[i * 6 + 4], cb[i * 6 + 5], rgb, alpha);
        }
    }

    private static void box(VertexConsumer c, PoseStack.Pose pose, double x0, double y0, double z0, double x1, double y1, double z1, int rgb, int a) {
        line(c, pose, x0, y0, z0, x1, y0, z0, rgb, a);
        line(c, pose, x1, y0, z0, x1, y0, z1, rgb, a);
        line(c, pose, x1, y0, z1, x0, y0, z1, rgb, a);
        line(c, pose, x0, y0, z1, x0, y0, z0, rgb, a);
        line(c, pose, x0, y1, z0, x1, y1, z0, rgb, a);
        line(c, pose, x1, y1, z0, x1, y1, z1, rgb, a);
        line(c, pose, x1, y1, z1, x0, y1, z1, rgb, a);
        line(c, pose, x0, y1, z1, x0, y1, z0, rgb, a);
        line(c, pose, x0, y0, z0, x0, y1, z0, rgb, a);
        line(c, pose, x1, y0, z0, x1, y1, z0, rgb, a);
        line(c, pose, x1, y0, z1, x1, y1, z1, rgb, a);
        line(c, pose, x0, y0, z1, x0, y1, z1, rgb, a);
    }

    private static void line(VertexConsumer c, PoseStack.Pose pose, double ax, double ay, double az, double bx, double by, double bz, int rgb, int alpha) {
        float dx = (float) (bx - ax), dy = (float) (by - ay), dz = (float) (bz - az);
        float l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (l < 1e-5F) return;
        dx /= l;
        dy /= l;
        dz /= l;
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        c.addVertex(pose, (float) (ax - camX), (float) (ay - camY), (float) (az - camZ)).setColor(r, g, b, alpha).setNormal(pose, dx, dy, dz);
        c.addVertex(pose, (float) (bx - camX), (float) (by - camY), (float) (bz - camZ)).setColor(r, g, b, alpha).setNormal(pose, dx, dy, dz);
    }
}

package local.maidbrain.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalDouble;
import local.maidbrain.net.Payloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Draws the paths the server sends for {@code /maidbrain path show} (0.16.1; the dust particles before were hard to see in
 * grass): lines through the steps at her feet height, coloured by move, the steps behind her dim; the step she's making
 * for as a small box; a cyan line from her to the point her steering aims at; with {@code search}, a small cross on each
 * block the search looked at, from blue (reached soon) to red (late), bright where it went on from. The path and her
 * aim are drawn through the ground; the search's crosses only where they can be seen, or a big search hides everything.
 */
public final class PathLines {
    private PathLines() {}

    /** Per maid (entity id): the path last sent and her progress on it. */
    private static final Map<Integer, Payloads.PathView> VIEWS = new HashMap<>();
    private static final Map<Integer, Payloads.PathProgress> PROGRESS = new HashMap<>();

    public static void onView(Payloads.PathView v) {
        if (v.xs().length == 0) {
            VIEWS.remove(v.maid());
            PROGRESS.remove(v.maid());
        } else {
            VIEWS.put(v.maid(), v);
        }
    }

    public static void onProgress(Payloads.PathProgress p) {
        Payloads.PathView v = VIEWS.get(p.maid());
        if (v != null && v.seq() == p.seq()) PROGRESS.put(p.maid(), p);
    }

    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        VIEWS.clear();
        PROGRESS.clear();
    }

    /** The shown maids now (for the client test). */
    public static int shown() {
        return VIEWS.size();
    }

    /** Lines drawn over everything, and lines hidden behind blocks (both 3 pixels wide, see-through colours allowed). */
    private static final class Types extends RenderType {
        private Types(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
            super(name, format, mode, size, crumbling, sort, setup, clear);
        }

        static RenderType lines(String name, double width, boolean through) {
            return create(name, DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES, 1 << 16, false, false,
                    CompositeState.builder()
                            .setShaderState(RENDERTYPE_LINES_SHADER)
                            .setLineState(new LineStateShard(OptionalDouble.of(width)))
                            .setLayeringState(VIEW_OFFSET_Z_LAYERING)
                            .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                            .setOutputState(ITEM_ENTITY_TARGET)
                            .setWriteMaskState(COLOR_WRITE)
                            .setCullState(NO_CULL)
                            .setDepthTestState(through ? NO_DEPTH_TEST : LEQUAL_DEPTH_TEST)
                            .createCompositeState(false));
        }

        static final RenderType THROUGH = lines("maidbrain_path_through", 3.0, true);
        static final RenderType HIDDEN = lines("maidbrain_path_search", 2.0, false);
    }

    // the moves, as the planner numbers them (Planner.Move), and 127 a door
    private static final int START = 0, WALK = 1, DIAGONAL = 2, STEP_UP = 3, JUMP = 4, DROP = 5, CLIMB_UP = 6, CLIMB_DOWN = 7, SWIM = 8, INTO_WATER = 9,
            OUT_OF_WATER = 10, OFF_LADDER = 11, DOOR = 127;

    private static int colour(int move, boolean tlm) {
        if (tlm) return 0x9A9A9A;
        return switch (move) {
            case CLIMB_UP, CLIMB_DOWN, OFF_LADDER -> 0xFFD933;
            case SWIM, INTO_WATER, OUT_OF_WATER -> 0x4D99FF;
            case JUMP, DROP -> 0xFF4D4D;
            case DOOR -> 0xFF9933;
            default -> 0xF2F2F2;
        };
    }

    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || VIEWS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 cam = event.getCamera().getPosition();
        camX = cam.x;
        camY = cam.y;
        camZ = cam.z;
        PoseStack.Pose pose = event.getPoseStack().last(); // the view's turn is on the model-view stack; positions are relative to the camera
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        // the searches first (behind blocks), then the paths over everything
        VertexConsumer hidden = buffers.getBuffer(Types.HIDDEN);
        for (Payloads.PathView v : VIEWS.values()) search(hidden, pose, v);
        buffers.endBatch(Types.HIDDEN);
        VertexConsumer through = buffers.getBuffer(Types.THROUGH);
        for (Map.Entry<Integer, Payloads.PathView> e : VIEWS.entrySet()) {
            Payloads.PathView v = e.getValue();
            Payloads.PathProgress p = PROGRESS.get(e.getKey());
            int next = p != null ? p.next() : v.next();
            path(through, pose, v, next);
            Entity maid = mc.level.getEntity(e.getKey());
            if (maid != null && p != null) {
                Vec3 at = maid.getPosition(partial);
                line(through, pose, at.x, at.y + 0.1, at.z, p.aimX(), p.aimY() + 0.1, p.aimZ(), 0x33E6E6, 255);
            }
        }
        buffers.endBatch(Types.THROUGH);
    }

    private static double camX, camY, camZ;

    private static void path(VertexConsumer c, PoseStack.Pose pose, Payloads.PathView v, int next) {
        int n = v.xs().length;
        int from = Math.max(1, next - 12);
        for (int i = from; i < n; i++) {
            double ax = v.xs()[i - 1] + 0.5, ay = v.feet()[i - 1] + 0.08, az = v.zs()[i - 1] + 0.5;
            double bx = v.xs()[i] + 0.5, by = v.feet()[i] + 0.08, bz = v.zs()[i] + 0.5;
            int move = v.moves()[i] & 0xFF;
            int alpha = i < next ? 70 : 235;
            if (move == JUMP || move == DROP || move == CLIMB_UP || move == CLIMB_DOWN || move == STEP_UP) {
                // up or down first where she jumps up or climbs, across first where she drops: as she moves
                boolean upFirst = by > ay;
                line(c, pose, ax, ay, az, upFirst ? ax : bx, upFirst ? by : ay, upFirst ? az : bz, colour(move, v.tlm()), alpha);
                line(c, pose, upFirst ? ax : bx, upFirst ? by : ay, upFirst ? az : bz, bx, by, bz, colour(move, v.tlm()), alpha);
                continue;
            }
            line(c, pose, ax, ay, az, bx, by, bz, colour(move, v.tlm()), alpha);
            if (i >= next) line(c, pose, bx, by, bz, bx, by + 0.15, bz, colour(move, v.tlm()), alpha); // a tick at each step
        }
        if (next < n) box(c, pose, v.xs()[next] + 0.5, v.feet()[next] + 0.08, v.zs()[next] + 0.5, 0.18, 0x33E6E6);
        if (n > 0) box(c, pose, v.xs()[n - 1] + 0.5, v.feet()[n - 1] + 0.08, v.zs()[n - 1] + 0.5, 0.3, v.reached() ? 0x66FF66 : 0xFF6666);
    }

    private static void search(VertexConsumer c, PoseStack.Pose pose, Payloads.PathView v) {
        int m = v.searched();
        if (m == 0 || v.xs().length == 0) return;
        float max = 1;
        for (int i = 0; i < m; i++) max = Math.max(max, v.sticks()[i]);
        int x0 = v.xs()[0], y0 = v.ys()[0], z0 = v.zs()[0];
        for (int i = 0; i < m; i++) {
            double x = x0 + v.sx()[i] + 0.5, y = v.sfeet()[i] + 0.04, z = z0 + v.sz()[i] + 0.5;
            boolean expanded = (v.sflags()[i] & 1) != 0;
            float t = v.sticks()[i] / max;
            int rgb = heat(t);
            int alpha = expanded ? 200 : 90;
            double s = expanded ? 0.16 : 0.1;
            line(c, pose, x - s, y, z, x + s, y, z, rgb, alpha);
            line(c, pose, x, y, z - s, x, y, z + s, rgb, alpha);
        }
    }

    /** Blue (0) through green and yellow to red (1). */
    private static int heat(float t) {
        t = Math.max(0, Math.min(1, t));
        float r, g, b;
        if (t < 0.33F) {
            float u = t / 0.33F;
            r = 0.2F;
            g = 0.4F + 0.5F * u;
            b = 1F - 0.6F * u;
        } else if (t < 0.66F) {
            float u = (t - 0.33F) / 0.33F;
            r = 0.2F + 0.8F * u;
            g = 0.9F;
            b = 0.4F - 0.3F * u;
        } else {
            float u = (t - 0.66F) / 0.34F;
            r = 1F;
            g = 0.9F - 0.7F * u;
            b = 0.1F;
        }
        return ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    private static void box(VertexConsumer c, PoseStack.Pose pose, double x, double y, double z, double s, int rgb) {
        double x0 = x - s, x1 = x + s, z0 = z - s, z1 = z + s, y1 = y + 2 * s;
        for (double yy : new double[] {y, y1}) {
            line(c, pose, x0, yy, z0, x1, yy, z0, rgb, 255);
            line(c, pose, x1, yy, z0, x1, yy, z1, rgb, 255);
            line(c, pose, x1, yy, z1, x0, yy, z1, rgb, 255);
            line(c, pose, x0, yy, z1, x0, yy, z0, rgb, 255);
        }
        line(c, pose, x0, y, z0, x0, y1, z0, rgb, 255);
        line(c, pose, x1, y, z0, x1, y1, z0, rgb, 255);
        line(c, pose, x1, y, z1, x1, y1, z1, rgb, 255);
        line(c, pose, x0, y, z1, x0, y1, z1, rgb, 255);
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

package local.maidbrain.client;

import local.maidbrain.MaidBrain;
import local.maidbrain.net.Payloads;
import local.maidbrain.world.MapWaypoints;
import xaero.common.minimap.waypoints.Waypoint;
import xaero.hud.minimap.BuiltInHudModules;
import xaero.hud.minimap.module.MinimapSession;
import xaero.hud.minimap.waypoint.WaypointColor;
import xaero.hud.minimap.waypoint.WaypointPurpose;
import xaero.hud.minimap.waypoint.set.WaypointSet;
import xaero.hud.minimap.world.MinimapWorld;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 0.21.6: the household's marked places as ordinary waypoints in a set of their own, "Maid Brain", on Xaero's Minimap
 * (only touched with Xaero's Minimap installed). Kept in step with the places the server sends: on joining, within a
 * second of a change, and on changing dimension (Xaero keeps a world per dimension; each gets its dimension's places).
 * Only that set is changed, and saved with Xaero's own writer; the server doesn't read it back as map places
 * ({@link MapWaypoints#OWN_SET}). Colours: aqua for the household's, pink for a maid's own. Xaero draws a set that isn't
 * the current one when "Render all waypoint sets" is on.
 */
public final class XaeroPlaces {
    private static List<Payloads.MapPlace> latest;
    private static MinimapWorld appliedWorld;
    private static String appliedSig = "";
    private static boolean broken;

    private XaeroPlaces() {}

    static void onPlaces(List<Payloads.MapPlace> places) {
        latest = List.copyOf(places);
        apply();
    }

    static void tick() {
        if (latest != null) apply();
    }

    /** What the set should hold in this dimension, as one string (to see when it changed). */
    static String signature(List<Payloads.MapPlace> l) {
        StringBuilder sb = new StringBuilder();
        for (Payloads.MapPlace p : l) sb.append(p.name()).append('@').append(p.x()).append(',').append(p.y()).append(',').append(p.z()).append(p.own() ? "*" : "").append(';');
        return sb.toString();
    }

    /** Puts the current dimension's places into the set, if anything changed; saves Xaero's world file then. */
    public static void apply() {
        if (broken || latest == null) return;
        try {
            MinimapSession session = BuiltInHudModules.MINIMAP.getCurrentSession();
            if (session == null) return;
            MinimapWorld world = session.getWorldManager().getCurrentWorld();
            if (world == null || world.getDimId() == null) return;
            String dim = world.getDimId().location().toString();
            List<Payloads.MapPlace> here = new ArrayList<>();
            for (Payloads.MapPlace p : latest) if (p.dim().equals(dim)) here.add(p);
            String sig = signature(here);
            if (world == appliedWorld && sig.equals(appliedSig)) return;
            WaypointSet set = world.getWaypointSet(MapWaypoints.OWN_SET);
            if (set == null && here.isEmpty()) {
                appliedWorld = world;
                appliedSig = sig;
                return;
            }
            if (set == null) {
                world.addWaypointSet(MapWaypoints.OWN_SET);
                set = world.getWaypointSet(MapWaypoints.OWN_SET);
                if (set == null) return;
            }
            if (!sig.equals(signatureOf(set))) {
                set.clear();
                for (Payloads.MapPlace p : here) {
                    set.add(new Waypoint(p.x(), p.y(), p.z(), p.name(), initials(p.name()), p.own() ? WaypointColor.PINK : WaypointColor.AQUA,
                            WaypointPurpose.NORMAL, false, true)); // not temporary; with its height
                }
                session.getWorldManagerIO().saveWorld(world);
            }
            appliedWorld = world;
            appliedSig = sig;
        } catch (Throwable t) { // another Xaero's Minimap than 26.6: leave the map alone
            broken = true;
            MaidBrain.LOG.warn("Maid Brain: couldn't put her places on Xaero's Minimap ({}); leaving it alone", t.toString());
        }
    }

    /** What the set holds now, as {@link #signature} writes it (pink: a maid's own). */
    static String signatureOf(WaypointSet set) {
        StringBuilder sb = new StringBuilder();
        for (Waypoint w : set.getWaypoints()) sb.append(w.getName()).append('@').append(w.getX()).append(',').append(w.getY()).append(',').append(w.getZ())
                .append(w.getWaypointColor() == WaypointColor.PINK ? "*" : "").append(w.isYIncluded() ? "" : "~").append(';');
        return sb.toString();
    }

    /** One or two letters for the waypoint's icon: "the bandit camp" → "BC", "Home" → "H". */
    static String initials(String name) {
        StringBuilder sb = new StringBuilder();
        for (String w : name.replaceAll("^(?i)(the|our|my|your) ", "").split("[\\s_-]+")) {
            if (!w.isEmpty() && Character.isLetterOrDigit(w.charAt(0))) sb.append(Character.toUpperCase(w.charAt(0)));
            if (sb.length() == 2) break;
        }
        return sb.isEmpty() ? "?" : sb.toString().toUpperCase(Locale.ROOT);
    }

    /** For the client test: the names in the set now, or null without a session or set. */
    public static List<String> names() {
        MinimapSession session = BuiltInHudModules.MINIMAP.getCurrentSession();
        if (session == null || session.getWorldManager().getCurrentWorld() == null) return null;
        WaypointSet set = session.getWorldManager().getCurrentWorld().getWaypointSet(MapWaypoints.OWN_SET);
        if (set == null) return null;
        List<String> out = new ArrayList<>();
        for (Waypoint w : set.getWaypoints()) out.add(w.getName() + (w.isYIncluded() ? "" : " (no height)"));
        return out;
    }
}

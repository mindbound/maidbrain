package local.maidbrain.senses;

import net.minecraft.world.level.Level;

/**
 * How long ago, in her words (0.19.0): "just now", "a little while ago", "this morning", "last night", "yesterday
 * afternoon", "3 days ago". Days run from 06:00, as the game's days do (and as "day 3" in her container memory).
 * <p>
 * The time of day then is the time of day now less the game ticks between, so a night slept through counts as night:
 * something seen at dusk before sleeping is "last night" in the morning.
 */
public final class Ages {
    private Ages() {}

    /** A game hour, in ticks. */
    static final long HOUR = 1000;

    public static String words(Level level, long then) {
        return words(level.getGameTime(), level.getDayTime(), then);
    }

    /** {@code now} and {@code dayTime}: the game time and time of day now; {@code then}: a game time. */
    public static String words(long now, long dayTime, long then) {
        long ago = Math.max(0, now - then);
        if (ago < 200) return "just now";
        if (ago < HOUR) return "a little while ago";
        long thenDay = Math.floorDiv(dayTime - ago, 24000L), today = Math.floorDiv(dayTime, 24000L);
        String part = part(Math.floorMod(dayTime - ago, 24000L));
        long days = today - thenDay;
        long hours = ago / HOUR;
        String about = hours < 2 ? "about an hour ago" : "about " + hours + " hours ago";
        if (days == 0) return (part.equals("night") ? "tonight" : "this " + part) + " (" + about + ")";
        if (days == 1) return part.equals("night") ? "last night" : "yesterday " + part;
        return days + " days ago";
    }

    /** "morning" (06–12), "afternoon" (12–18), "evening" (18–22), "night" (22–06), from a time of day in ticks (0 = 06:00). */
    static String part(long tod) {
        long h = (tod / HOUR + 6) % 24;
        return h >= 6 && h < 12 ? "morning" : h >= 12 && h < 18 ? "afternoon" : h >= 18 && h < 22 ? "evening" : "night";
    }
}

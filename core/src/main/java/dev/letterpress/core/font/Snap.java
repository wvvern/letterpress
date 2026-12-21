package dev.letterpress.core.font;

import java.util.ArrayList;
import java.util.List;

final class Snap {
    private static final float MOST_LEAN_OF_A_SIDE = 0.15f;
    private static final float WHOLE = 0.02f, SAME_PLACE = 0.01f;
    private static final float MOST_MOVE = 1f, MOST_CHANGE_OF_WIDTH = 0.5f;
    private static final float LEAST_SHARE_OF_ROOM = 0.4f, ROOM_THAT_STAYS = 1f;
    private static final float LEAST_SHARED_LENGTH = 0.5f, LEAST_LENGTH_OF_WIDTH = 0.5f;
    private static final float LEAST_STEM = 0.05f;

    private static final class Side {
        final float at, from, to;

        Side(float at, float from, float to) {
            this.at = at;
            this.from = Math.min(from, to);
            this.to = Math.max(from, to);
        }

        float sharedLength(Side other) {
            return Math.min(to, other.to) - Math.max(from, other.from);
        }
    }

    private Snap() {}

    static Outline fitted(Outline picture, float margin, float hardness, float leastSide, float mostStem) {
        float turn = picture.turn();
        float[] x = fitted(picture.x, picture.y, picture.ends, -turn, margin, hardness, leastSide, mostStem);
        float[] y = fitted(picture.y, picture.x, picture.ends, turn, margin, hardness, leastSide, mostStem);
        return new Outline(x, y, picture.ends);
    }

    private static float[] fitted(float[] u, float[] v, int[] ends, float inkAfterASideAlongV, float margin, float hardness,
                                  float leastSide, float mostStem) {
        if (u.length == 0) return u;
        List<Side> starts = new ArrayList<Side>(), stops = new ArrayList<Side>();
        for (int polygon = 0, first = 0; polygon < ends.length; first = ends[polygon++]) {
            collectSides(u, v, first, ends[polygon] - first, inkAfterASideAlongV, leastSide, starts, stops);
        }
        if (starts.isEmpty() || stops.isEmpty()) return u;
        float least = u[0], most = u[0];
        for (float value : u) {
            least = Math.min(least, value);
            most = Math.max(most, value);
        }
        Knots knots = new Knots(2 * starts.size() + 2, least, most, margin);
        starts.sort((a, b) -> Float.compare(a.at, b.at));
        for (Side start : starts) {
            Side stop = stopOf(start, stops, mostStem);
            if (stop == null) continue;
            stops.remove(stop);
            float inkStart = start.at - margin, width = stop.at + margin - inkStart;
            if (width < LEAST_STEM) continue;
            float whole = width + hardness * (Math.max(1, Math.round(width)) - width);
            if (whole <= 2f * margin) continue;
            float best = bestPlace(knots, start.at, stop.at, candidatePlaces(inkStart, width, whole), whole, margin);
            if (Float.isNaN(best)) continue;
            knots.add(start.at, best + margin);
            knots.add(stop.at, best + whole - margin);
        }
        return knots.isEmpty() ? u : knots.moved(u);
    }

    private static float[] candidatePlaces(float inkStart, float width, float whole) {
        if (isWhole(inkStart)) return new float[] {Math.round(inkStart)};
        if (isWhole(inkStart + width)) return new float[] {Math.round(inkStart + width) - whole};
        float wanted = inkStart + (width - whole) / 2f, nearest = Math.round(wanted);
        return new float[] {nearest, nearest > wanted ? nearest - 1f : nearest + 1f};
    }

    private static float bestPlace(Knots knots, float start, float stop, float[] places, float whole, float margin) {
        for (float place : places) {
            if (roomKeptAt(knots, start, stop, place, whole, margin, true) >= 0f) return place;
        }
        float best = Float.NaN, bestRoom = -1f;
        for (float place : places) {
            float room = roomKeptAt(knots, start, stop, place, whole, margin, false);
            if (room >= 0f && room > bestRoom) {
                best = place;
                bestRoom = room;
            }
        }
        return best;
    }

    private static float roomKeptAt(Knots knots, float start, float stop, float place, float whole, float margin, boolean strict) {
        float newStart = place + margin, newStop = place + whole - margin;
        if (Math.abs(newStart - start) > MOST_MOVE || Math.abs(newStop - stop) > MOST_MOVE + MOST_CHANGE_OF_WIDTH) return -1f;
        return knots.roomKept(start, newStart, stop, newStop, strict);
    }

    private static final class Knots {
        private final float[] from, to;
        private final float most, firstRow, rowsEnd;
        private int count = 1;

        Knots(int room, float least, float most, float margin) {
            from = new float[room];
            to = new float[room];
            from[0] = to[0] = least;
            this.most = most;
            firstRow = (float) Math.floor(least - margin + WHOLE) + margin;
            rowsEnd = (float) Math.ceil(most + margin - WHOLE) - margin;
        }

        boolean isEmpty() {
            return count == 1;
        }

        float roomKept(float start, float newStart, float stop, float newStop, boolean everyRoomKeepsItsShare) {
            float before = start - from[count - 1], newBefore = newStart - to[count - 1], after = most - stop, newAfter = most - newStop;
            // A dash or a bar is one stroke, so it can move anywhere in the pixels that it touches. Between them it can lose all its ink.
            if (start - from[0] <= SAME_PLACE && after <= SAME_PLACE) {
                return newStart >= firstRow - SAME_PLACE && newStop <= rowsEnd + SAME_PLACE ? 0f : -1f;
            }
            if (before < -SAME_PLACE || newBefore < -SAME_PLACE || newAfter < -SAME_PLACE) return -1f;
            if (before <= SAME_PLACE && newBefore > SAME_PLACE || after <= SAME_PLACE && newAfter > SAME_PLACE) return -1f;
            boolean keepsBefore = newBefore >= LEAST_SHARE_OF_ROOM * before, keepsAfter = newAfter >= LEAST_SHARE_OF_ROOM * after;
            if (everyRoomKeepsItsShare) return keepsBefore && keepsAfter ? before + after : -1f;
            if (!keepsBefore && before >= ROOM_THAT_STAYS || !keepsAfter && after >= ROOM_THAT_STAYS) return -1f;
            return (keepsBefore ? before : 0f) + (keepsAfter ? after : 0f);
        }

        void add(float source, float target) {
            if (source - from[count - 1] <= SAME_PLACE) {
                if (count == 1) to[0] = target;
                return;
            }
            from[count] = source;
            to[count++] = target;
        }

        float[] moved(float[] u) {
            if (most - from[count - 1] > SAME_PLACE) {
                from[count] = to[count] = most;
                count++;
            }
            float[] out = new float[u.length];
            for (int i = 0; i < u.length; i++) {
                int after = 1;
                while (after < count - 1 && from[after] < u[i]) after++;
                float span = from[after] - from[after - 1];
                out[i] = span <= 0f ? to[after] : to[after - 1] + (u[i] - from[after - 1]) / span * (to[after] - to[after - 1]);
            }
            return out;
        }
    }

    private static boolean isWhole(float value) {
        return Math.abs(value - Math.round(value)) <= WHOLE;
    }

    private static Side stopOf(Side start, List<Side> stops, float mostStem) {
        Side nearest = null;
        for (Side stop : stops) {
            float width = stop.at - start.at;
            if (width <= 0f || width > mostStem || nearest != null && stop.at >= nearest.at) continue;
            float shared = start.sharedLength(stop);
            if (shared >= LEAST_SHARED_LENGTH * Math.min(start.to - start.from, stop.to - stop.from) && shared >= LEAST_LENGTH_OF_WIDTH * width) {
                nearest = stop;
            }
        }
        return nearest;
    }

    private static void collectSides(float[] u, float[] v, int first, int count, float inkAfterASideAlongV, float leastSide,
                                     List<Side> starts, List<Side> stops) {
        if (count < 3) return;
        int[] direction = new int[count];
        int turnAt = -1;
        for (int i = 0; i < count; i++) {
            int a = first + i, b = first + (i + 1) % count;
            float du = u[b] - u[a], dv = v[b] - v[a];
            direction[i] = dv != 0f && Math.abs(du) <= MOST_LEAN_OF_A_SIDE * Math.abs(dv) ? dv > 0f ? 1 : -1 : 0;
            if (i > 0 && direction[i] != direction[i - 1]) turnAt = i;
        }
        if (turnAt < 0) return;
        for (int walked = 0; walked < count; ) {
            int runStart = (turnAt + walked) % count, length = 1;
            while (walked + length < count && direction[(runStart + length) % count] == direction[runStart]) length++;
            walked += length;
            if (direction[runStart] == 0) continue;
            boolean inkAfter = direction[runStart] * inkAfterASideAlongV > 0f;
            float at = u[first + runStart];
            for (int i = 1; i <= length; i++) {
                float next = u[first + (runStart + i) % count];
                at = inkAfter ? Math.min(at, next) : Math.max(at, next);
            }
            Side side = new Side(at, v[first + runStart], v[first + (runStart + length) % count]);
            if (side.to - side.from >= leastSide) (inkAfter ? starts : stops).add(side);
        }
    }
}

package oopproject.models;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/** The smallest available room that seats the group is the suggested assignment. */
public final class RoomAssignment {
    private RoomAssignment() {}

    public static <T> List<T> bestFit(Collection<T> rooms, int groupSize, Predicate<T> available,
                                      ToIntFunction<T> capacity, Function<T, String> roomId) {
        return rooms.stream().filter(room -> capacity.applyAsInt(room) >= groupSize)
                .filter(available)
                .sorted(Comparator.comparingInt(capacity).thenComparing(roomId))
                .toList();
    }
}

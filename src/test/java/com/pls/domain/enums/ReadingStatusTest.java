package com.pls.domain.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static com.pls.domain.enums.ReadingStatus.ABANDONED;
import static com.pls.domain.enums.ReadingStatus.CURRENTLY_READING;
import static com.pls.domain.enums.ReadingStatus.ON_HOLD;
import static com.pls.domain.enums.ReadingStatus.READ;
import static com.pls.domain.enums.ReadingStatus.TO_READ;
import static org.assertj.core.api.Assertions.assertThat;

class ReadingStatusTest {

    // The approved table of allowed changes, written out once so every pair is checked.
    private static final Map<ReadingStatus, Set<ReadingStatus>> ALLOWED = Map.of(
            TO_READ, EnumSet.of(CURRENTLY_READING, READ, ABANDONED),
            CURRENTLY_READING, EnumSet.of(TO_READ, READ, ON_HOLD, ABANDONED),
            READ, EnumSet.of(TO_READ, CURRENTLY_READING),
            ON_HOLD, EnumSet.of(TO_READ, CURRENTLY_READING, READ, ABANDONED),
            ABANDONED, EnumSet.of(TO_READ, CURRENTLY_READING));

    @Test
    @DisplayName("every status allows exactly the changes in the approved table")
    void transitionTable() {
        for (ReadingStatus from : ReadingStatus.values()) {
            for (ReadingStatus to : ReadingStatus.values()) {
                assertThat(from.canChangeTo(to))
                        .as(from + " -> " + to)
                        .isEqualTo(ALLOWED.get(from).contains(to));
            }
        }
    }

    @Test
    @DisplayName("a book can start as TO_READ, CURRENTLY_READING or READ only")
    void firstStatus() {
        assertThat(EnumSet.allOf(ReadingStatus.class).stream().filter(ReadingStatus::isAllowedAsFirst))
                .containsExactlyInAnyOrder(TO_READ, CURRENTLY_READING, READ);
    }

    @Test
    @DisplayName("rating is allowed in every status except TO_READ")
    void rating() {
        assertThat(EnumSet.allOf(ReadingStatus.class).stream().filter(s -> !s.allowsRating()))
                .containsExactly(TO_READ);
    }
}

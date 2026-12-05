package com.pls.domain.enums;

/**
 * State pattern: every status knows its own rules - which statuses may come next
 * and whether a rating is allowed. ReadingEntry asks its current status instead of using a big switch.
 */
public enum ReadingStatus {

    TO_READ(true) {
        @Override
        public boolean canChangeTo(ReadingStatus next) {
            return next == CURRENTLY_READING || next == READ || next == ABANDONED;
        }

        // You cannot rate a book you have not started.
        @Override
        public boolean allowsRating() {
            return false;
        }
    },

    CURRENTLY_READING(true) {
        @Override
        public boolean canChangeTo(ReadingStatus next) {
            return next != CURRENTLY_READING;
        }
    },

    READ(true) {
        // Back to TO_READ, or CURRENTLY_READING for a re-read.
        @Override
        public boolean canChangeTo(ReadingStatus next) {
            return next == TO_READ || next == CURRENTLY_READING;
        }
    },

    ON_HOLD(false) {
        @Override
        public boolean canChangeTo(ReadingStatus next) {
            return next != ON_HOLD;
        }
    },

    ABANDONED(false) {
        @Override
        public boolean canChangeTo(ReadingStatus next) {
            return next == TO_READ || next == CURRENTLY_READING;
        }
    };

    // Whether a book can start with this status (you cannot pause or abandon a book you never had).
    private final boolean allowedAsFirst;

    ReadingStatus(boolean allowedAsFirst) {
        this.allowedAsFirst = allowedAsFirst;
    }

    public abstract boolean canChangeTo(ReadingStatus next);

    public boolean allowsRating() {
        return true;
    }

    public boolean isAllowedAsFirst() {
        return allowedAsFirst;
    }
}

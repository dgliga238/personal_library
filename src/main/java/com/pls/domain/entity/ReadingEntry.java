package com.pls.domain.entity;

import com.pls.domain.enums.ReadingStatus;
import com.pls.exception.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * One user's reading data for one book: the current status and an optional rating.
 * The context of the State pattern: every rule check is handed to the current ReadingStatus.
 */
@Entity
@Table(name = "reading_entries")
public class ReadingEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false, updatable = false)
    private Book book;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20)
    private ReadingStatus status;

    @Column(name = "rating")
    private Integer rating;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ReadingEntry() {
    }

    private ReadingEntry(User user, Book book, ReadingStatus firstStatus) {
        this.user = user;
        this.book = book;
        this.status = firstStatus;
    }

    public static ReadingEntry start(User user, Book book, ReadingStatus firstStatus) {
        if (!firstStatus.isAllowedAsFirst()) {
            throw new BusinessRuleException("A book cannot start as " + firstStatus);
        }
        return new ReadingEntry(user, book, firstStatus);
    }

    public void changeStatus(ReadingStatus next) {
        if (!status.canChangeTo(next)) {
            throw new BusinessRuleException("The status cannot change from " + status + " to " + next);
        }
        if (rating != null && !next.allowsRating()) {
            throw new BusinessRuleException("Remove the rating before moving the book to " + next);
        }
        status = next;
        updatedAt = Instant.now();
    }

    public void rate(int stars) {
        if (!status.allowsRating()) {
            throw new BusinessRuleException("A book cannot be rated while it is " + status);
        }
        rating = stars;
        updatedAt = Instant.now();
    }

    public void removeRating() {
        rating = null;
        updatedAt = Instant.now();
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Book getBook() {
        return book;
    }

    public ReadingStatus getStatus() {
        return status;
    }

    public Integer getRating() {
        return rating;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}

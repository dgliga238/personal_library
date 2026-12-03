package com.pls.domain.entity;

import com.pls.domain.enums.CopyCondition;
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
import java.time.LocalDate;

@Entity
@Table(name = "book_copies")
public class BookCopy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false, updatable = false)
    private Book book;

    // Ownership is never transferred .
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false, updatable = false)
    private User owner;

    @Enumerated(EnumType.STRING)
    @Column(name = "copy_condition", nullable = false, length = 10)
    private CopyCondition condition;

    @Column(name = "acquisition_date")
    private LocalDate acquisitionDate;

    @Column(name = "copy_note", length = 1000)
    private String note;

    // The owner's willingness to lend; whether the copy is on loan right now comes from the loans table .
    @Column(nullable = false)
    private boolean lendable = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected BookCopy() {
    }

    public BookCopy(Book book, User owner, CopyCondition condition) {
        this.book = book;
        this.owner = owner;
        this.condition = condition;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Book getBook() {
        return book;
    }

    public User getOwner() {
        return owner;
    }

    public CopyCondition getCondition() {
        return condition;
    }

    public LocalDate getAcquisitionDate() {
        return acquisitionDate;
    }

    public String getNote() {
        return note;
    }

    public boolean isLendable() {
        return lendable;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCondition(CopyCondition condition) {
        this.condition = condition;
    }

    public void setAcquisitionDate(LocalDate acquisitionDate) {
        this.acquisitionDate = acquisitionDate;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public void setLendable(boolean lendable) {
        this.lendable = lendable;
    }

    @Override
    public String toString() {
        return "BookCopy{id=" + id + ", condition=" + condition + ", lendable=" + lendable + "}";
    }
}

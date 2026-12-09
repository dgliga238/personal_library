package com.pls.domain.entity;

import com.pls.domain.enums.LoanStatus;
import com.pls.exception.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

/**
 * A book the user borrowed from someone without an account, e.g. a friend.
 * The friend cannot record anything, so the borrower records the borrowing and the return.
 */
@Entity
@Table(name = "external_borrowings")
public class ExternalBorrowing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "borrower_id", nullable = false, updatable = false)
    private User borrower;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false, updatable = false)
    private Book book;

    @Column(name = "lender_name", nullable = false, length = 100)
    private String lenderName;

    @Column(name = "lender_description", length = 255)
    private String lenderDescription;

    @Column(name = "borrowed_on", nullable = false)
    private LocalDate borrowedOn;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "returned_on")
    private LocalDate returnedOn;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ExternalBorrowing() {
    }

    public ExternalBorrowing(User borrower, Book book, String lenderName, String lenderDescription,
                             LocalDate borrowedOn, LocalDate dueDate) {
        this.borrower = borrower;
        this.book = book;
        this.lenderName = lenderName;
        this.lenderDescription = lenderDescription;
        this.borrowedOn = borrowedOn;
        this.dueDate = dueDate;
    }

    public boolean isOpen() {
        return returnedOn == null;
    }

    public void markReturned(LocalDate today) {
        if (!isOpen()) {
            throw new BusinessRuleException("This book was already given back");
        }
        returnedOn = today;
    }

    public LoanStatus status(LocalDate today) {
        return LoanStatus.of(dueDate, returnedOn, today);
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Book getBook() {
        return book;
    }

    public String getLenderName() {
        return lenderName;
    }

    public String getLenderDescription() {
        return lenderDescription;
    }

    public LocalDate getBorrowedOn() {
        return borrowedOn;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LocalDate getReturnedOn() {
        return returnedOn;
    }
}

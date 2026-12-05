package com.pls.domain.entity;

import com.pls.domain.enums.LoanStatus;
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
 * One copy lent by its owner. The borrower is either a registered user or an external person
 * (a name, optionally a short description), never both. Loans are created by a LoanFactory.
 */
@Entity
@Table(name = "loans")
public class Loan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Becomes null if the copy is deleted later; the book stays, so the history remains readable.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "copy_id")
    private BookCopy copy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false, updatable = false)
    private Book book;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lender_id", nullable = false, updatable = false)
    private User lender;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "borrower_id", updatable = false)
    private User borrower;

    @Column(name = "external_borrower_name", length = 100, updatable = false)
    private String externalBorrowerName;

    @Column(name = "external_borrower_description", length = 255, updatable = false)
    private String externalBorrowerDescription;

    @Column(name = "loan_date", nullable = false, updatable = false)
    private LocalDate loanDate;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "return_date")
    private LocalDate returnDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Loan() {
    }

    public Loan(BookCopy copy, LocalDate loanDate, LocalDate dueDate) {
        this.copy = copy;
        this.book = copy.getBook();
        this.lender = copy.getOwner();
        this.loanDate = loanDate;
        this.dueDate = dueDate;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public void lendToUser(User borrower) {
        this.borrower = borrower;
    }

    public void lendToExternalPerson(String name, String description) {
        this.externalBorrowerName = name;
        this.externalBorrowerDescription = description;
    }

    public void markReturned(LocalDate returnDate) {
        this.returnDate = returnDate;
    }

    public boolean isOpen() {
        return returnDate == null;
    }

    public LoanStatus status(LocalDate today) {
        if (isOpen()) {
            return today.isAfter(dueDate) ? LoanStatus.OVERDUE : LoanStatus.ACTIVE;
        }
        return returnDate.isAfter(dueDate) ? LoanStatus.RETURNED_LATE : LoanStatus.RETURNED;
    }

    public Long getId() {
        return id;
    }

    public BookCopy getCopy() {
        return copy;
    }

    public Book getBook() {
        return book;
    }

    public User getLender() {
        return lender;
    }

    public User getBorrower() {
        return borrower;
    }

    public String getExternalBorrowerName() {
        return externalBorrowerName;
    }

    public String getExternalBorrowerDescription() {
        return externalBorrowerDescription;
    }

    public LocalDate getLoanDate() {
        return loanDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

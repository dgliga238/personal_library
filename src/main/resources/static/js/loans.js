// "Loans": lend a book (to a user or to a friend without an account), record returns,
// and see the books you lent and the books you borrowed.

if (requireLogin()) {
    renderMenu("loans");
}

const lendForm = document.getElementById("lend-form");
const openOnly = document.getElementById("open-only");

const LOAN_BADGES = {
    ACTIVE: ["blue", "On loan"],
    OVERDUE: ["red", "Overdue"],
    RETURNED: ["green", "Returned"],
    RETURNED_LATE: ["grey", "Returned late"]
};

function loanBadge(loan) {
    const [colour, text] = LOAN_BADGES[loan.status];
    return el("span", { className: "badge " + colour }, text);
}

function isOpen(loan) {
    return loan.status === "ACTIVE" || loan.status === "OVERDUE";
}

// "Lent on 6 Dec 2026 · return by 20 Dec 2026 · returned 18 Dec 2026"
function loanDates(loan) {
    return ["Lent on " + formatDate(loan.loanDate),
        "return by " + formatDate(loan.dueDate),
        loan.returnDate ? "returned " + formatDate(loan.returnDate) : null].filter(Boolean).join(" · ");
}

// ---------- Books I lent ----------

async function loadLent(page = 0) {
    try {
        // With "only not returned" ticked we ask for a big page and keep the open loans.
        const response = await api.lentLoans(openOnly.checked ? { size: 100 } : { page: page });
        const loans = openOnly.checked ? response.content.filter(isOpen) : response.content;
        const list = document.getElementById("lent");
        if (loans.length === 0) {
            list.replaceChildren(el("li", { className: "empty" },
                openOnly.checked ? "All your books are at home." : "You have not lent any books yet."));
        } else {
            list.replaceChildren(...loans.map(lentRow));
        }
        if (openOnly.checked) {
            document.getElementById("lent-pager").replaceChildren();
        } else {
            renderPager(document.getElementById("lent-pager"), response, loadLent);
        }
    } catch (error) {
        showMessage(errorText(error));
    }
}

function lentRow(loan) {
    const borrower = loan.borrowerUsername
        ? "to " + loan.borrowerUsername
        : "to " + loan.externalName + (loan.externalDescription ? " (" + loan.externalDescription + ")" : "");
    return el("li", {},
        bookCover(loan.book),
        el("div", { className: "info" },
            el("div", { className: "title" }, loan.book.title),
            el("div", { className: "muted" }, "Lent " + borrower),
            el("div", { className: "muted" }, loanDates(loan))
        ),
        loanBadge(loan),
        isOpen(loan)
            ? el("div", { className: "actions" },
                el("button", { className: "small", onClick: () => markReturned(loan) }, "Mark returned"))
            : null
    );
}

async function markReturned(loan) {
    try {
        await api.returnLoan(loan.id);
        showMessage("\"" + loan.book.title + "\" is back home", "success");
        loadLent();
    } catch (error) {
        showMessage(errorText(error));
    }
}

openOnly.addEventListener("change", () => loadLent(0));

// ---------- Books I borrowed ----------
// Two sources in one list: loans from registered users (read-only: the lender records them)
// and books borrowed from people without an account (you record them and their return yourself).

async function loadBorrowed() {
    try {
        const [fromUsers, fromOthers] = await Promise.all([
            api.borrowedLoans({ size: 100 }),
            api.borrowings({ size: 100 })
        ]);
        const rows = [
            ...fromUsers.content.map(loan => ({ date: loan.loanDate, row: borrowedFromUserRow(loan) })),
            ...fromOthers.content.map(borrowing => ({ date: borrowing.borrowedOn, row: borrowedFromOtherRow(borrowing) }))
        ].sort((a, b) => b.date.localeCompare(a.date));   // newest first

        const list = document.getElementById("borrowed");
        if (rows.length === 0) {
            list.replaceChildren(el("li", { className: "empty" }, "You have not borrowed any books."));
        } else {
            list.replaceChildren(...rows.map(item => item.row));
        }
    } catch (error) {
        showMessage(errorText(error));
    }
}

function borrowedFromUserRow(loan) {
    return el("li", {},
        bookCover(loan.book),
        el("div", { className: "info" },
            el("div", { className: "title" }, loan.book.title),
            el("div", { className: "muted" }, "From " + loan.lenderUsername),
            el("div", { className: "muted" }, loanDates(loan))
        ),
        loanBadge(loan)
    );
}

function borrowedFromOtherRow(borrowing) {
    const from = borrowing.lenderName + (borrowing.lenderDescription ? " (" + borrowing.lenderDescription + ")" : "");
    const dates = ["Borrowed on " + formatDate(borrowing.borrowedOn),
        borrowing.dueDate ? "return by " + formatDate(borrowing.dueDate) : null,
        borrowing.returnedOn ? "given back " + formatDate(borrowing.returnedOn) : null].filter(Boolean).join(" · ");
    return el("li", {},
        bookCover(borrowing.book),
        el("div", { className: "info" },
            el("div", { className: "title" }, borrowing.book.title),
            el("div", { className: "muted" }, "From " + from),
            el("div", { className: "muted" }, dates)
        ),
        loanBadge(borrowing),
        el("div", { className: "actions" },
            isOpen(borrowing)
                ? el("button", { className: "small", onClick: () => giveBack(borrowing) }, "Mark given back")
                : null,
            el("button", { className: "small danger", onClick: () => deleteBorrowing(borrowing) }, "Delete")
        )
    );
}

async function giveBack(borrowing) {
    try {
        await api.returnBorrowing(borrowing.id);
        showMessage("\"" + borrowing.book.title + "\" given back to " + borrowing.lenderName, "success");
        loadBorrowed();
    } catch (error) {
        showMessage(errorText(error));
    }
}

async function deleteBorrowing(borrowing) {
    if (!confirm("Delete the record of \"" + borrowing.book.title + "\" borrowed from " + borrowing.lenderName + "?")) {
        return;
    }
    try {
        await api.deleteBorrowing(borrowing.id);
        showMessage("Record deleted", "success");
        loadBorrowed();
    } catch (error) {
        showMessage(errorText(error));
    }
}

// ---------- Record a book I borrowed from someone without an account ----------

const borrowForm = document.getElementById("borrow-form");

document.getElementById("borrow-button").addEventListener("click", () => {
    borrowForm.reset();
    borrowForm.elements.borrowedOn.value = todayIso();
    borrowForm.hidden = false;
    borrowForm.elements.title.focus();
});
document.getElementById("borrow-cancel").addEventListener("click", () => borrowForm.hidden = true);

borrowForm.addEventListener("submit", async event => {
    event.preventDefault();
    const f = borrowForm.elements;
    if (!f.lenderName.value.trim()) {
        showMessage("Enter who lent you the book");
        f.lenderName.focus();
        return;
    }
    if (f.dueDate.value && f.borrowedOn.value && f.dueDate.value < f.borrowedOn.value) {
        showMessage("The return date cannot be before the day you borrowed the book");
        return;
    }
    try {
        const borrowing = await api.recordBorrowing({
            title: f.title.value.trim() || null,
            authors: f.authors.value.trim() || null,
            isbn: f.isbn.value.trim() || null,
            genre: f.genre.value.trim() || null,
            lenderName: f.lenderName.value.trim(),
            lenderDescription: f.lenderDescription.value.trim() || null,
            borrowedOn: f.borrowedOn.value || null,
            dueDate: f.dueDate.value || null
        });
        borrowForm.hidden = true;
        showMessage("Saved: \"" + borrowing.book.title + "\" borrowed from " + borrowing.lenderName, "success");
        loadBorrowed();
    } catch (error) {
        showMessage(errorText(error));
    }
});

// ---------- Lend form ----------

// Books that can be lent now: lendable and not already on loan.
async function fillBookChoice(preselectedCopyId) {
    const [copies, lent] = await Promise.all([
        api.listCopies({ lendable: true, size: 100 }),
        api.lentLoans({ size: 100 })
    ]);
    const onLoan = new Set(lent.content.filter(isOpen).map(loan => loan.copyId));
    const available = copies.content.filter(copy => !onLoan.has(copy.id));
    const select = lendForm.elements.copyId;
    if (available.length === 0) {
        select.replaceChildren(el("option", { value: "" }, "No books available to lend"));
        return;
    }
    select.replaceChildren(...available.map(copy =>
        el("option", { value: copy.id }, copy.book.title + " - " + copy.book.authors)));
    if (preselectedCopyId && available.some(copy => String(copy.id) === preselectedCopyId)) {
        select.value = preselectedCopyId;
    }
}

async function openLendForm(preselectedCopyId) {
    lendForm.reset();
    lendForm.elements.loanDate.value = todayIso();
    lendForm.elements.dueDate.value = addDays(todayIso(), 14);
    showBorrowerFields();
    lendForm.elements.copyId.replaceChildren(el("option", { value: "" }, "Loading..."));
    lendForm.hidden = false;
    try {
        await fillBookChoice(preselectedCopyId);
    } catch (error) {
        showMessage(errorText(error));
    }
}

function addDays(isoDate, days) {
    const date = new Date(isoDate + "T00:00:00Z");
    date.setUTCDate(date.getUTCDate() + days);
    return date.toISOString().slice(0, 10);
}

function borrowerType() {
    return lendForm.elements.borrowerType.value;
}

function showBorrowerFields() {
    document.getElementById("user-fields").hidden = borrowerType() !== "user";
    document.getElementById("external-fields").hidden = borrowerType() !== "external";
}

lendForm.querySelectorAll("input[name=borrowerType]").forEach(radio =>
    radio.addEventListener("change", showBorrowerFields));

// Only the fields of the chosen borrower type are sent; the backend checks that exactly one kind is given.
lendForm.addEventListener("submit", async event => {
    event.preventDefault();
    const f = lendForm.elements;
    if (!f.copyId.value) {
        showMessage("Choose a book to lend");
        return;
    }
    // A friendly message for the most common mistake; every other rule is checked by the backend.
    const nameField = borrowerType() === "user" ? f.borrowerUsername : f.externalName;
    if (!nameField.value.trim()) {
        showMessage(borrowerType() === "user" ? "Enter the username of the borrower" : "Enter your friend's name");
        nameField.focus();
        return;
    }
    const data = { loanDate: f.loanDate.value || null, dueDate: f.dueDate.value || null };
    if (borrowerType() === "user") {
        data.borrowerUsername = f.borrowerUsername.value.trim() || null;
    } else {
        data.externalName = f.externalName.value.trim() || null;
        data.externalDescription = f.externalDescription.value.trim() || null;
    }
    try {
        const loan = await api.lend(f.copyId.value, data);
        lendForm.hidden = true;
        showMessage("\"" + loan.book.title + "\" lent to " + (loan.borrowerUsername || loan.externalName), "success");
        openOnly.checked = true;
        loadLent();
    } catch (error) {
        showMessage(errorText(error));
    }
});

document.getElementById("lend-button").addEventListener("click", () => openLendForm());
document.getElementById("cancel-button").addEventListener("click", () => lendForm.hidden = true);

if (Auth.isLoggedIn()) {
    loadLent();
    loadBorrowed();
    // Coming from "Lend" in My library: loans.html?copy=12 opens the form with that book chosen.
    const copyFromLibrary = new URLSearchParams(window.location.search).get("copy");
    if (copyFromLibrary) {
        openLendForm(copyFromLibrary);
    }
}

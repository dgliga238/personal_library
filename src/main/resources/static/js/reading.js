// "Reading": a reading status and a 1-5 star rating for each book, and the history of status changes.
// The page offers every status; the backend (State pattern) decides which changes are allowed
// and its message is shown when a change is refused.

if (requireLogin()) {
    renderMenu("reading");
}

const STATUSES = ["TO_READ", "CURRENTLY_READING", "READ", "ON_HOLD", "ABANDONED"];

const list = document.getElementById("entries");
const statusFilter = document.getElementById("status-filter");
const addForm = document.getElementById("add-form");

statusFilter.replaceChildren(
    el("option", { value: "" }, "All statuses"),
    ...STATUSES.map(status => el("option", { value: status }, label(status))));
addForm.elements.status.replaceChildren(...STATUSES.map(status => el("option", { value: status }, label(status))));

// ---------- The list ----------

async function loadEntries(page = 0) {
    try {
        const response = await api.readingList({ status: statusFilter.value, page: page });
        if (response.content.length === 0) {
            list.replaceChildren(el("li", { className: "empty" }, statusFilter.value
                ? "No books with this status."
                : "You are not tracking any books yet. Use \"Track a book\" to start."));
        } else {
            list.replaceChildren(...response.content.map(entryRow));
        }
        renderPager(document.getElementById("pager"), response, loadEntries);
    } catch (error) {
        showMessage(errorText(error));
    }
}

function entryRow(entry) {
    const row = el("li", { className: "with-details" });
    const book = entry.book;

    const statusSelect = el("select", { className: "status", "aria-label": "Reading status of " + book.title },
        STATUSES.map(status => el("option", { value: status, selected: status === entry.status }, label(status))));
    statusSelect.addEventListener("change", async () => {
        try {
            await api.changeStatus(book.id, statusSelect.value);
            showMessage("\"" + book.title + "\" is now " + label(statusSelect.value).toLowerCase(), "success");
            loadEntries();
        } catch (error) {
            statusSelect.value = entry.status;   // put the old status back
            showMessage(errorText(error));
        }
    });

    const historyButton = el("button", { className: "small", onClick: () => toggleHistory(row, book) }, "History");

    row.append(
        bookCover(book),
        el("div", { className: "info" },
            el("div", { className: "title" }, book.title),
            el("div", { className: "muted" }, book.authors),
            ratingStars(entry)
        ),
        statusSelect,
        el("div", { className: "actions" }, historyButton)
    );
    return row;
}

// Five star buttons. Clicking a star saves that rating; "clear" removes it.
function ratingStars(entry) {
    const stars = el("div", { className: "stars", role: "group", "aria-label": "Rating" });
    for (let value = 1; value <= 5; value++) {
        stars.append(el("button", {
            className: entry.rating && value <= entry.rating ? "on" : null,
            title: value + (value === 1 ? " star" : " stars"),
            "aria-label": value + (value === 1 ? " star" : " stars"),
            onClick: () => rate(entry, value)
        }, "★"));
    }
    if (entry.rating) {
        stars.append(el("button", { className: "clear", onClick: () => clearRating(entry) }, "clear"));
    }
    return stars;
}

async function rate(entry, value) {
    try {
        await api.rate(entry.book.id, value);
        loadEntries();
    } catch (error) {
        showMessage(errorText(error));
    }
}

async function clearRating(entry) {
    try {
        await api.removeRating(entry.book.id);
        loadEntries();
    } catch (error) {
        showMessage(errorText(error));
    }
}

// The history is saved by the backend's Observer every time the status changes.
async function toggleHistory(row, book) {
    const open = row.querySelector(".history");
    if (open) {
        open.remove();
        return;
    }
    try {
        const changes = await api.readingHistory(book.id);
        row.append(el("div", { className: "history" },
            el("ol", {}, changes.map(change => el("li", {},
                formatDateTime(change.changedAt) + ": " +
                (change.previousStatus ? label(change.previousStatus) + " → " : "started as ") +
                label(change.newStatus))))));
    } catch (error) {
        showMessage(errorText(error));
    }
}

function formatDateTime(instant) {
    return new Date(instant).toLocaleString("en-GB",
        { day: "numeric", month: "short", year: "numeric", hour: "2-digit", minute: "2-digit" });
}

statusFilter.addEventListener("change", () => loadEntries(0));

// ---------- Track a new book ----------

// Books from my library that could be tracked: own copies and borrowed books
// (from users and from others), minus those already tracked.
async function openAddForm() {
    try {
        const [copies, borrowed, borrowedFromOthers, tracked] = await Promise.all([
            api.listCopies({ size: 100 }),
            api.borrowedLoans({ size: 100 }),
            api.borrowings({ size: 100 }),
            api.readingList({ size: 100 })
        ]);
        const trackedIds = new Set(tracked.content.map(entry => entry.book.id));
        const books = new Map();
        copies.content.forEach(copy => books.set(copy.book.id, copy.book));
        borrowed.content.forEach(loan => books.set(loan.book.id, loan.book));
        borrowedFromOthers.content.forEach(borrowing => books.set(borrowing.book.id, borrowing.book));
        const choices = [...books.values()]
            .filter(book => !trackedIds.has(book.id))
            .sort((a, b) => a.title.localeCompare(b.title));

        addForm.elements.bookId.replaceChildren(...(choices.length > 0
            ? choices.map(book => el("option", { value: book.id }, book.title + " - " + book.authors))
            : [el("option", { value: "" }, "All the books in your library are already tracked")]));
        addForm.elements.status.value = "TO_READ";
        addForm.hidden = false;
    } catch (error) {
        showMessage(errorText(error));
    }
}

addForm.addEventListener("submit", async event => {
    event.preventDefault();
    const bookId = addForm.elements.bookId.value;
    if (!bookId) {
        showMessage("Choose a book from your library");
        return;
    }
    try {
        const entry = await api.changeStatus(bookId, addForm.elements.status.value);
        addForm.hidden = true;
        showMessage("Now tracking \"" + entry.book.title + "\"", "success");
        loadEntries();
    } catch (error) {
        showMessage(errorText(error));
    }
});

document.getElementById("add-button").addEventListener("click", openAddForm);
document.getElementById("cancel-button").addEventListener("click", () => addForm.hidden = true);

if (Auth.isLoggedIn()) {
    loadEntries();
}

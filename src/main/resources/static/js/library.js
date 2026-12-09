// "My library": list, search, add, edit and delete your own book copies.

if (requireLogin()) {
    renderMenu("library");
}

const form = document.getElementById("copy-form");
const list = document.getElementById("copies");
const filters = {
    search: document.getElementById("search"),
    genre: document.getElementById("genre"),
    lendableOnly: document.getElementById("lendable-only"),
    sort: document.getElementById("sort")
};

let currentPage = 0;
let editingCopyId = null;   // null = the form adds a new book

// ---------- Loading the list ----------

async function loadCopies(page = 0) {
    currentPage = page;
    const sort = filters.sort.value;
    try {
        // The copies and my open loans are loaded together, to show "Lent to ..." on each book.
        const [copies, lent] = await Promise.all([
            api.listCopies({
                q: filters.search.value.trim(),
                genre: filters.genre.value.trim(),
                lendable: filters.lendableOnly.checked ? true : "",
                sort: sort,
                direction: sort === "dateAdded" ? "desc" : "asc",
                page: page
            }),
            api.lentLoans({ size: 100 })
        ]);
        const openLoans = new Map(lent.content
            .filter(loan => loan.status === "ACTIVE" || loan.status === "OVERDUE")
            .map(loan => [loan.copyId, loan]));
        renderCopies(copies, openLoans);
    } catch (error) {
        showMessage(errorText(error));
    }
}

function renderCopies(pageResponse, openLoans) {
    document.getElementById("count").textContent = "· " + pageResponse.totalElements + " books";
    if (pageResponse.content.length === 0) {
        list.replaceChildren(el("li", { className: "empty" }, hasFilters()
            ? "No books match your search."
            : "Your library is empty. Add your first book with the button above."));
    } else {
        list.replaceChildren(...pageResponse.content.map(copy => copyRow(copy, openLoans.get(copy.id))));
    }
    renderPager(document.getElementById("pager"), pageResponse, loadCopies);
    rememberGenres(pageResponse.content);
}

function copyRow(copy, openLoan) {
    const book = copy.book;
    const details = [book.authors, book.genre, label(copy.condition)].filter(Boolean).join(" · ");
    return el("li", {},
        bookCover(book),
        el("div", { className: "info" },
            el("div", { className: "title" }, book.title),
            el("div", { className: "muted" }, details),
            copy.note ? el("div", { className: "muted" }, "Note: " + copy.note) : null
        ),
        statusBadge(copy, openLoan),
        el("div", { className: "actions" },
            copy.lendable && !openLoan
                ? el("a", { className: "button small", href: "loans.html?copy=" + copy.id }, "Lend")
                : null,
            el("button", { className: "small", onClick: () => openEditForm(copy) }, "Edit"),
            el("button", { className: "small danger", onClick: () => deleteCopy(copy) }, "Delete")
        )
    );
}

// On loan (blue, or red when overdue), at home and lendable (green), or not lendable (grey).
function statusBadge(copy, openLoan) {
    if (openLoan) {
        const borrower = openLoan.borrowerUsername || openLoan.externalName;
        const overdue = openLoan.status === "OVERDUE";
        return el("span", { className: "badge " + (overdue ? "red" : "blue") },
            (overdue ? "Overdue · " : "Lent to ") + borrower + " · due " + formatDate(openLoan.dueDate));
    }
    return copy.lendable
        ? el("span", { className: "badge green" }, "At home")
        : el("span", { className: "badge grey" }, "Not lendable");
}

function hasFilters() {
    return filters.search.value.trim() !== "" || filters.genre.value.trim() !== "" || filters.lendableOnly.checked;
}

// Genres already used become suggestions in the genre fields.
const knownGenres = new Set();

function rememberGenres(copies) {
    copies.forEach(copy => copy.book.genre && knownGenres.add(copy.book.genre));
    document.getElementById("genre-list").replaceChildren(...[...knownGenres].sort().map(g => el("option", { value: g })));
}

// ---------- Add and edit ----------

function openAddForm() {
    editingCopyId = null;
    form.reset();
    document.getElementById("form-title").textContent = "Add a book";
    document.getElementById("save-button").textContent = "Add book";
    document.getElementById("book-fields").hidden = false;
    form.hidden = false;
    form.elements.title.focus();
}

// When editing, only the copy's own data can change; the book details (title, author...) are shared.
function openEditForm(copy) {
    editingCopyId = copy.id;
    form.reset();
    document.getElementById("form-title").textContent = "Edit: " + copy.book.title;
    document.getElementById("save-button").textContent = "Save changes";
    document.getElementById("book-fields").hidden = true;
    form.elements.condition.value = copy.condition;
    form.elements.acquisitionDate.value = copy.acquisitionDate || "";
    form.elements.note.value = copy.note || "";
    form.elements.lendable.checked = copy.lendable;
    form.hidden = false;
    form.scrollIntoView({ behavior: "smooth" });
}

function closeForm() {
    form.hidden = true;
    editingCopyId = null;
}

function emptyToNull(value) {
    const text = (value || "").trim();
    return text === "" ? null : text;
}

form.addEventListener("submit", async event => {
    event.preventDefault();
    const f = form.elements;
    const copyData = {
        condition: f.condition.value,
        acquisitionDate: emptyToNull(f.acquisitionDate.value),
        note: emptyToNull(f.note.value),
        lendable: f.lendable.checked
    };
    try {
        if (editingCopyId === null) {
            await api.addCopy({
                ...copyData,
                title: emptyToNull(f.title.value),
                authors: emptyToNull(f.authors.value),
                isbn: emptyToNull(f.isbn.value),
                genre: emptyToNull(f.genre.value),
                publisher: emptyToNull(f.publisher.value),
                publicationYear: f.publicationYear.value ? Number(f.publicationYear.value) : null
            });
            showMessage("Book added", "success");
        } else {
            await api.updateCopy(editingCopyId, copyData);
            showMessage("Changes saved", "success");
        }
        closeForm();
        loadCopies(currentPage);
    } catch (error) {
        showMessage(errorText(error));
    }
});

async function deleteCopy(copy) {
    if (!confirm("Delete \"" + copy.book.title + "\" from your library?")) {
        return;
    }
    try {
        await api.deleteCopy(copy.id);
        showMessage("Book deleted", "success");
        loadCopies(currentPage);
    } catch (error) {
        showMessage(errorText(error));
    }
}

document.getElementById("add-button").addEventListener("click", openAddForm);
document.getElementById("cancel-button").addEventListener("click", closeForm);

// ---------- Search and filters ----------

// Wait until the user stops typing for 300 ms, then search.
let searchTimer;

function searchSoon() {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(() => loadCopies(0), 300);
}

filters.search.addEventListener("input", searchSoon);
filters.genre.addEventListener("input", searchSoon);
filters.lendableOnly.addEventListener("change", () => loadCopies(0));
filters.sort.addEventListener("change", () => loadCopies(0));

if (Auth.isLoggedIn()) {
    loadCopies();
}

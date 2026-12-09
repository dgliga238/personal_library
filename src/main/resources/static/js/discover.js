// "Discover": search other users, see their public profile and browse their library.
// Everything here comes from the backend's DiscoveryFacade, which only returns public data
// (no email, no private notes, no borrower names).

if (requireLogin()) {
    renderMenu("discover");
}

const AVAILABILITY_BADGES = {
    AVAILABLE: ["green", "Available"],
    ON_LOAN: ["blue", "On loan"],
    NOT_LENDABLE: ["grey", "Not lendable"]
};

const params = new URLSearchParams(window.location.search);
const chosenUser = params.get("user");

// ---------- Search for users ----------

async function searchUsers(page = 0) {
    const query = document.getElementById("user-query").value.trim();
    const results = document.getElementById("user-results");
    if (query === "") {
        results.replaceChildren(el("p", { className: "muted" }, "Type part of a username, for example \"an\"."));
        document.getElementById("user-pager").replaceChildren();
        return;
    }
    try {
        const response = await api.searchUsers({ q: query, page: page });
        results.replaceChildren(...(response.content.length === 0
            ? [el("p", { className: "muted" }, "No users found.")]
            : response.content.map(userCard)));
        renderPager(document.getElementById("user-pager"), response, searchUsers);
    } catch (error) {
        showMessage(errorText(error));
    }
}

function userCard(profile) {
    return el("a", { className: "user-card", href: "discover.html?user=" + encodeURIComponent(profile.username) },
        el("div", { className: "avatar", "aria-hidden": "true" }, initials(profile.username)),
        el("div", {},
            el("div", { className: "title" }, profile.displayName || profile.username),
            el("div", { className: "muted" }, "@" + profile.username + " · " + bookCount(profile.copyCount))
        )
    );
}

function bookCount(count) {
    return count + (count === 1 ? " book" : " books");
}

document.getElementById("user-search").addEventListener("submit", event => {
    event.preventDefault();
    searchUsers(0);
});

// ---------- One user's profile and library ----------

async function showUser(username) {
    document.getElementById("search-view").hidden = true;
    document.getElementById("user-view").hidden = false;
    try {
        const profile = await api.userProfile(username);
        document.title = profile.username + " - Personal Library System";
        document.getElementById("profile").replaceChildren(
            el("div", { className: "avatar large", "aria-hidden": "true" }, initials(profile.username)),
            el("div", {},
                el("h1", {}, profile.displayName || profile.username),
                el("div", { className: "muted" },
                    "@" + profile.username + " · member since " + formatDate(profile.memberSince) +
                    " · " + bookCount(profile.copyCount)),
                profile.bio ? el("p", { className: "bio" }, profile.bio) : null
            )
        );
        loadBooks(0);
    } catch (error) {
        document.getElementById("profile").hidden = true;
        showMessage(errorText(error));
    }
}

async function loadBooks(page = 0) {
    try {
        const response = await api.userCopies(chosenUser, {
            q: document.getElementById("book-search").value.trim(),
            lendable: document.getElementById("available-only").checked ? true : "",
            page: page
        });
        const grid = document.getElementById("books");
        grid.replaceChildren(...(response.content.length === 0
            ? [el("p", { className: "muted" }, "No books to show.")]
            : response.content.map(bookCard)));
        renderPager(document.getElementById("books-pager"), response, loadBooks);
    } catch (error) {
        showMessage(errorText(error));
    }
}

function bookCard(copy) {
    const [colour, text] = AVAILABILITY_BADGES[copy.availability];
    return el("div", { className: "book-card" },
        bookCover(copy.book, "large"),
        el("div", { className: "title" }, copy.book.title),
        el("div", { className: "muted" }, copy.book.authors),
        el("div", {}, el("span", { className: "badge " + colour }, text))
    );
}

let bookSearchTimer;
document.getElementById("book-search").addEventListener("input", () => {
    clearTimeout(bookSearchTimer);
    bookSearchTimer = setTimeout(() => loadBooks(0), 300);
});
document.getElementById("available-only").addEventListener("change", () => loadBooks(0));

if (Auth.isLoggedIn()) {
    if (chosenUser) {
        showUser(chosenUser);
    } else {
        searchUsers();
    }
}

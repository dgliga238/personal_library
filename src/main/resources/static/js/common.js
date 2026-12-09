// Small helpers shared by every page: building HTML safely, the menu, messages and book covers.

// el("p", { className: "muted" }, "Hello") creates <p class="muted">Hello</p>.
// Text is always added as text, never as HTML, so names typed by users cannot inject code.
function el(tag, attributes, ...children) {
    const element = document.createElement(tag);
    Object.entries(attributes || {}).forEach(([name, value]) => {
        if (value === undefined || value === null || value === false) {
            return;
        }
        if (name.startsWith("on")) {
            element.addEventListener(name.substring(2).toLowerCase(), value);
        } else if (name === "className") {
            element.className = value;
        } else if (value === true) {
            element.setAttribute(name, "");
        } else {
            element.setAttribute(name, value);
        }
    });
    children.flat().forEach(child => {
        if (child === undefined || child === null || child === false) {
            return;
        }
        element.append(child instanceof Node ? child : document.createTextNode(String(child)));
    });
    return element;
}

// Pages that need a login call this first.
function requireLogin() {
    if (!Auth.isLoggedIn()) {
        window.location.href = "index.html";
        return false;
    }
    return true;
}

const MENU = [
    { page: "library", label: "My library", href: "library.html" },
    { page: "loans", label: "Loans", href: "loans.html" },
    { page: "reading", label: "Reading", href: "reading.html" },
    { page: "discover", label: "Discover", href: "discover.html" }
];

function renderMenu(activePage) {
    const header = document.getElementById("menu");
    const links = MENU.map(item =>
        el("a", { href: item.href, className: item.page === activePage ? "active" : null }, item.label));
    const logout = el("button", {
        className: "link", onClick: () => {
            Auth.clear();
            window.location.href = "index.html";
        }
    }, "Log out");
    header.replaceChildren(
        el("a", { href: "library.html", className: "brand" }, "PLS"),
        el("nav", {}, links),
        el("div", { className: "user" },
            el("a", { href: "profile.html", className: activePage === "profile" ? "active" : null }, Auth.username()),
            logout)
    );
}

// One message box per page (<div id="message">). Errors stay; success messages disappear after 3 s.
let messageTimer;

function showMessage(text, kind = "error") {
    const box = document.getElementById("message");
    clearTimeout(messageTimer);
    box.className = "message " + kind;
    box.textContent = text;
    box.hidden = false;
    if (kind === "success") {
        messageTimer = setTimeout(() => box.hidden = true, 3000);
    }
}

function hideMessage() {
    document.getElementById("message").hidden = true;
}

// The backend message, plus the field errors if there are any: "Validation failed: title must not be blank".
function errorText(error) {
    if (error.fieldErrors && error.fieldErrors.length > 0) {
        return error.message + ": " + error.fieldErrors.map(f => f.field + " " + f.message).join(", ");
    }
    return error.message;
}

// Cover picture from Open Library when the book has an ISBN; otherwise, or if the picture is missing,
// a coloured box with the first letter of the title.
function bookCover(book, size = "small") {
    const placeholder = () => el("div", { className: "cover placeholder " + size, "aria-hidden": "true" },
        (book.title || "?").charAt(0).toUpperCase());
    if (!book.isbn) {
        return placeholder();
    }
    const image = el("img", {
        className: "cover " + size,
        alt: "Cover of " + book.title,
        loading: "lazy",
        src: "https://covers.openlibrary.org/b/isbn/" + encodeURIComponent(book.isbn) + "-M.jpg?default=false"
    });
    image.addEventListener("error", () => image.replaceWith(placeholder()));
    return image;
}

function initials(username) {
    return (username || "?").substring(0, 2).toUpperCase();
}

// "2026-12-20" -> "20 Dec 2026"
function formatDate(isoDate) {
    if (!isoDate) {
        return "";
    }
    return new Date(isoDate).toLocaleDateString("en-GB", { day: "numeric", month: "short", year: "numeric" });
}

function todayIso() {
    const now = new Date();
    return new Date(now.getTime() - now.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
}

// Turns an enum name into words: CURRENTLY_READING -> "Currently reading"
function label(enumName) {
    const words = enumName.toLowerCase().replace(/_/g, " ");
    return words.charAt(0).toUpperCase() + words.slice(1);
}

// "Previous / Page 1 of 3 / Next" under a list. onChange(newPage) loads that page.
function renderPager(container, pageResponse, onChange) {
    if (pageResponse.totalPages <= 1) {
        container.replaceChildren();
        return;
    }
    container.replaceChildren(
        el("button", { disabled: pageResponse.page === 0, onClick: () => onChange(pageResponse.page - 1) }, "Previous"),
        el("span", { className: "muted" }, "Page " + (pageResponse.page + 1) + " of " + pageResponse.totalPages),
        el("button", {
            disabled: pageResponse.page + 1 >= pageResponse.totalPages,
            onClick: () => onChange(pageResponse.page + 1)
        }, "Next")
    );
}

// The only file that talks to the backend. Pages never build URLs themselves; they call these functions.

const API_BASE = "/api/v1";

// The login is kept in sessionStorage: it is forgotten when the browser tab is closed.
const Auth = {
    save(username, password) {
        sessionStorage.setItem("pls.auth", toBase64(username + ":" + password));
        sessionStorage.setItem("pls.user", username);
    },
    header() {
        const token = sessionStorage.getItem("pls.auth");
        return token ? "Basic " + token : null;
    },
    username() {
        return sessionStorage.getItem("pls.user");
    },
    isLoggedIn() {
        return this.header() !== null;
    },
    clear() {
        sessionStorage.removeItem("pls.auth");
        sessionStorage.removeItem("pls.user");
    }
};

// btoa only accepts plain ASCII, so the text is turned into UTF-8 bytes first.
function toBase64(text) {
    let binary = "";
    new TextEncoder().encode(text).forEach(byte => binary += String.fromCharCode(byte));
    return btoa(binary);
}

// An error answer from the backend (the ApiError JSON), or "server not reachable" (status 0).
class ApiError extends Error {
    constructor(status, message, fieldErrors) {
        super(message);
        this.status = status;
        this.fieldErrors = fieldErrors || [];
    }
}

async function request(method, path, body, authHeader = Auth.header()) {
    const headers = {};
    if (authHeader) {
        headers["Authorization"] = authHeader;
    }
    if (body !== undefined) {
        headers["Content-Type"] = "application/json";
    }

    let response;
    try {
        response = await fetch(API_BASE + path, {
            method,
            headers,
            body: body === undefined ? undefined : JSON.stringify(body)
        });
    } catch (e) {
        throw new ApiError(0, "Cannot reach the server. Is the application running?");
    }

    if (response.status === 204) {
        return null;
    }
    const data = await response.json().catch(() => null);
    if (!response.ok) {
        // The saved login no longer works: back to the login page.
        if (response.status === 401 && path !== "/auth/login") {
            Auth.clear();
            window.location.href = "index.html";
        }
        throw new ApiError(response.status, data && data.message ? data.message : "Something went wrong",
            data ? data.fieldErrors : []);
    }
    return data;
}

// { q: "dune", genre: "" } -> "?q=dune" (empty values are left out)
function toQuery(params) {
    const search = new URLSearchParams();
    Object.entries(params || {}).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== "") {
            search.append(key, value);
        }
    });
    const text = search.toString();
    return text ? "?" + text : "";
}

const api = {
    // Login and profile
    register: (username, email, password) =>
        request("POST", "/auth/register", { username, email, password }, null),
    async login(username, password) {
        try {
            const profile = await request("POST", "/auth/login", undefined, "Basic " + toBase64(username + ":" + password));
            // Save the real username, even if the user logged in with the email.
            Auth.save(profile.username, password);
            return profile;
        } catch (e) {
            if (e.status === 401) {
                throw new ApiError(401, "Wrong username or password");
            }
            throw e;
        }
    },
    myProfile: () => request("GET", "/me"),
    updateProfile: (displayName, bio) => request("PATCH", "/me", { displayName, bio }),

    // My book collection
    listCopies: (params) => request("GET", "/me/copies" + toQuery(params)),
    addCopy: (data) => request("POST", "/me/copies", data),
    updateCopy: (copyId, data) => request("PUT", "/me/copies/" + copyId, data),
    deleteCopy: (copyId) => request("DELETE", "/me/copies/" + copyId),

    // Loans
    lend: (copyId, data) => request("POST", "/me/copies/" + copyId + "/loans", data),
    returnLoan: (loanId) => request("POST", "/me/loans/" + loanId + "/return"),
    lentLoans: (params) => request("GET", "/me/loans/lent" + toQuery(params)),
    borrowedLoans: (params) => request("GET", "/me/loans/borrowed" + toQuery(params)),

    // Books borrowed from people without an account (recorded by the borrower)
    recordBorrowing: (data) => request("POST", "/me/borrowings", data),
    borrowings: (params) => request("GET", "/me/borrowings" + toQuery(params)),
    returnBorrowing: (borrowingId) => request("POST", "/me/borrowings/" + borrowingId + "/return"),
    deleteBorrowing: (borrowingId) => request("DELETE", "/me/borrowings/" + borrowingId),

    // Reading
    readingList: (params) => request("GET", "/me/reading" + toQuery(params)),
    trackNewBook: (data) => request("POST", "/me/reading", data),
    changeStatus: (bookId, status) => request("PUT", "/me/reading/" + bookId + "/status", { status }),
    rate: (bookId, rating) => request("PUT", "/me/reading/" + bookId + "/rating", { rating }),
    removeRating: (bookId) => request("DELETE", "/me/reading/" + bookId + "/rating"),
    readingHistory: (bookId) => request("GET", "/me/reading/" + bookId + "/history"),

    // Discover other users
    searchUsers: (params) => request("GET", "/users" + toQuery(params)),
    userProfile: (username) => request("GET", "/users/" + encodeURIComponent(username)),
    userCopies: (username, params) =>
        request("GET", "/users/" + encodeURIComponent(username) + "/copies" + toQuery(params))
};

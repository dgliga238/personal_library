// Login and registration page.

const loginForm = document.getElementById("login-form");
const registerForm = document.getElementById("register-form");

if (Auth.isLoggedIn()) {
    window.location.href = "library.html";
}

function showForm(form) {
    hideMessage();
    loginForm.hidden = form !== loginForm;
    registerForm.hidden = form !== registerForm;
}

document.getElementById("show-register").addEventListener("click", event => {
    event.preventDefault();
    showForm(registerForm);
});
document.getElementById("show-login").addEventListener("click", event => {
    event.preventDefault();
    showForm(loginForm);
});

loginForm.addEventListener("submit", async event => {
    event.preventDefault();
    const data = new FormData(loginForm);
    try {
        await api.login(data.get("username").trim(), data.get("password"));
        window.location.href = "library.html";
    } catch (error) {
        showMessage(errorText(error));
    }
});

// After registering, the user is logged in straight away.
registerForm.addEventListener("submit", async event => {
    event.preventDefault();
    const data = new FormData(registerForm);
    const username = data.get("username").trim();
    try {
        await api.register(username, data.get("email").trim(), data.get("password"));
        await api.login(username, data.get("password"));
        window.location.href = "library.html";
    } catch (error) {
        showMessage(errorText(error));
    }
});

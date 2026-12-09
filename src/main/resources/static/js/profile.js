// "My profile": your own account details, and the display name and bio that others can see.

if (requireLogin()) {
    renderMenu("profile");
}

const profileForm = document.getElementById("profile-form");

function showProfile(profile) {
    document.getElementById("username").textContent = profile.username;
    document.getElementById("email").textContent = profile.email;
    document.getElementById("member-since").textContent = formatDate(profile.memberSince);
    document.getElementById("public-link").href = "discover.html?user=" + encodeURIComponent(profile.username);
    profileForm.elements.displayName.value = profile.displayName || "";
    profileForm.elements.bio.value = profile.bio || "";
}

// An empty field clears the value.
profileForm.addEventListener("submit", async event => {
    event.preventDefault();
    try {
        const profile = await api.updateProfile(
            profileForm.elements.displayName.value.trim(),
            profileForm.elements.bio.value.trim());
        showProfile(profile);
        showMessage("Profile saved", "success");
    } catch (error) {
        showMessage(errorText(error));
    }
});

if (Auth.isLoggedIn()) {
    api.myProfile().then(showProfile).catch(error => showMessage(errorText(error)));
}

const bookingLinks = document.querySelectorAll(".auth-booking-link");
const authNavigationApiUrl = window.TRAVELER_API_BASE_URL ||
    `${window.location.protocol}//${window.location.hostname || "localhost"}:8080/api/auth`;
const signinButtons = document.getElementById("nav-auth");
const accountMenu = document.getElementById("nav-account");
const accountName = document.getElementById("nav-user-name");
const signoutButton = document.getElementById("nav-signout");

async function loadNavigationSession() {
    if (!signinButtons || !accountMenu) {
        return;
    }

    try {
        const response = await fetch(`${authNavigationApiUrl}/session`, {
            credentials: "include"
        });
        if (!response.ok) {
            throw new Error("Unable to load your account session.");
        }

        const session = await response.json();
        if (session.authenticated) {
            bookingLinks.forEach((link) => {
                link.hidden = true;
            });

            if (typeof session.name === "string") {
                accountName.textContent = session.name;
                signinButtons.hidden = true;
                accountMenu.hidden = false;
            }
        } else {
            bookingLinks.forEach((link) => {
                link.hidden = false;
            });
            signinButtons.hidden = false;
            accountMenu.hidden = true;
            accountName.textContent = "";
        }
    } catch (error) {
        console.error("Could not load the signed-in user.", error);
    }
}

if (signoutButton) {
    signoutButton.addEventListener("click", async () => {
        signoutButton.disabled = true;
        try {
            const response = await fetch(`${authNavigationApiUrl}/signout`, {
                method: "POST",
                credentials: "include"
            });
            if (!response.ok) {
                throw new Error("Could not sign out. Please try again.");
            }
            window.location.reload();
        } catch (error) {
            console.error(error);
            window.alert(error.message || "Could not sign out. Please try again.");
            signoutButton.disabled = false;
        }
    });
}

void loadNavigationSession();

window.addEventListener("pageshow", (event) => {
    if (event.persisted) {
        void loadNavigationSession();
    }
});

function openAuthentication(link) {
    if (window.TravelerAuthModal &&
        typeof window.TravelerAuthModal.open === "function" &&
        window.TravelerAuthModal.open(link.href, link)) {
        return;
    }
    window.location.assign(link.href);
}

bookingLinks.forEach((link) => {
    link.addEventListener("click", async (event) => {
        event.preventDefault();

        try {
            const response = await fetch(`${authNavigationApiUrl}/session`, {
                credentials: "include"
            });
            if (!response.ok) {
                throw new Error("Unable to check your sign-in status.");
            }

            const session = await response.json();
            if (session.authenticated) {
                const destination = session.role === "ADMIN"
                    ? "../admin/index.html"
                    : session.role === "AGENT"
                        ? "../agent/index.html"
                        : session.role === "USER" ? "../booking/index.html" : null;
                if (!destination) {
                    throw new Error("The server returned an invalid account role.");
                }
                window.location.assign(new URL(destination, window.location.href));
                return;
            }
        } catch (error) {
            openAuthentication(link);
            return;
        }

        openAuthentication(link);
    });
});


const signinForm = document.getElementById("signinForm");
const signupForm = document.getElementById("signupForm");
const authApiUrl = window.TRAVELER_API_BASE_URL ||
    `${window.location.protocol}//${window.location.hostname || "localhost"}:8080/api/auth`;
const isEmbeddedAuth = window.parent !== window &&
    new URLSearchParams(window.location.search).get("modal") === "1";

if (isEmbeddedAuth) {
    const closeLink = document.querySelector(".auth-close");
    if (closeLink) {
        closeLink.addEventListener("click", (event) => {
            event.preventDefault();
            window.parent.postMessage(
                { type: "traveler-auth-close" },
                window.location.origin
            );
        });
    }

    document.querySelectorAll(".auth-switch a").forEach((link) => {
        const destination = new URL(link.href, window.location.href);
        destination.searchParams.set("modal", "1");
        link.href = destination.href;
    });
}

function showMessage(element, text, type) {
    element.textContent = text;
    element.className = `auth-message ${type}`;
}

function getRoleDashboardUrl(role) {
    if (role === "ADMIN") {
        return new URL("../admin/index.html", window.location.href).href;
    }
    if (role === "AGENT") {
        return new URL("../agent/index.html", window.location.href).href;
    }
    if (role === "USER") {
        return new URL("../booking/index.html", window.location.href).href;
    }

    throw new Error("The server returned an invalid account role.");
}

function completeAuthentication(session) {
    const destination = getRoleDashboardUrl(session.role);
    if (isEmbeddedAuth) {
        window.parent.postMessage(
            { type: "traveler-auth-success", destination },
            window.location.origin
        );
        return;
    }
    window.location.assign(destination);
}

async function submitAuthRequest(endpoint, payload) {
    const response = await fetch(`${authApiUrl}/${endpoint}`, {
        method: "POST",
        credentials: "include",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
    });
    const result = await response.json();
    if (!response.ok) {
        throw new Error(result.message || "Unable to complete your request.");
    }
    return result;
}

if (signinForm) {
    signinForm.addEventListener("submit", async function (event) {
        event.preventDefault();

        const email = document.getElementById("signinEmail").value.trim();
        const password = document.getElementById("signinPassword").value;
        const message = document.getElementById("signinMessage");
        const button = signinForm.querySelector('button[type="submit"]');
        button.disabled = true;
        message.className = "auth-message";

        try {
            const session = await submitAuthRequest("signin", { email, password });
            completeAuthentication(session);
        } catch (error) {
            showMessage(message, error.message || "Could not connect to the server.", "error");
        } finally {
            button.disabled = false;
        }
    });
}

if (signupForm) {
    signupForm.addEventListener("submit", async function (event) {
        event.preventDefault();

        const name = document.getElementById("signupName").value.trim();
        const email = document.getElementById("signupEmail").value.trim();
        const password = document.getElementById("signupPassword").value;
        const message = document.getElementById("signupMessage");
        message.className = "auth-message";
        const button = signupForm.querySelector('button[type="submit"]');
        button.disabled = true;

        try {
            const session = await submitAuthRequest("signup", { name, email, password });
            completeAuthentication(session);
        } catch (error) {
            showMessage(message, error.message || "Could not connect to the server.", "error");
        } finally {
            button.disabled = false;
        }
    });
}

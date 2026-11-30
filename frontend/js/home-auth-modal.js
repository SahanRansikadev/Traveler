const authModal = document.getElementById("auth-modal");
const authModalFrame = document.getElementById("auth-modal-frame");
const authPagePattern = /\/(?:signin|signup)\/index\.html$/;
let authModalTrigger = null;

function openHomeAuthModal(href, trigger) {
    const destination = new URL(href, window.location.href);
    if (destination.origin !== window.location.origin ||
        !authPagePattern.test(destination.pathname)) {
        return false;
    }

    destination.searchParams.set("modal", "1");
    authModalTrigger = trigger || document.activeElement;
    authModalFrame.src = destination.href;
    document.body.classList.add("auth-modal-open");
    authModal.showModal();
    return true;
}

authModal.addEventListener("close", () => {
    authModalFrame.src = "about:blank";
    document.body.classList.remove("auth-modal-open");
    if (authModalTrigger && authModalTrigger.isConnected) {
        authModalTrigger.focus();
    }
    authModalTrigger = null;
});

authModal.addEventListener("click", (event) => {
    if (event.target === authModal) {
        authModal.close();
    }
});

document.addEventListener("click", (event) => {
    if (!(event.target instanceof Element)) {
        return;
    }

    const link = event.target.closest("a[href]");
    if (!link || link.classList.contains("auth-booking-link")) {
        return;
    }

    const destination = new URL(link.href, window.location.href);
    if (!authPagePattern.test(destination.pathname)) {
        return;
    }

    event.preventDefault();
    openHomeAuthModal(destination.href, link);
});

window.addEventListener("message", (event) => {
    if (event.origin !== window.location.origin ||
        !event.data ||
        typeof event.data !== "object") {
        return;
    }

    if (event.data.type === "traveler-auth-close") {
        if (authModal.open) {
            authModal.close();
        }
        return;
    }

    if (event.data.type !== "traveler-auth-success" ||
        typeof event.data.destination !== "string") {
        return;
    }

    const destination = new URL(event.data.destination, window.location.href);
    if (destination.origin === window.location.origin) {
        window.location.assign(destination.href);
    }
});

window.TravelerAuthModal = {
    open: openHomeAuthModal
};

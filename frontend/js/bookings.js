const loadingMessage = document.getElementById("bookingsLoading");
const errorMessage = document.getElementById("bookingsError");
const emptyState = document.getElementById("bookingsEmpty");
const bookingsList = document.getElementById("bookingsList");

let bookings = [];
let editingReference = null;
let loading = true;
let loadError = "";

function isBookingRecord(value) {
    return value !== null
        && typeof value === "object"
        && typeof value.reference === "string"
        && typeof value.bookingId === "string"
        && typeof value.bookingName === "string"
        && typeof value.name === "string"
        && typeof value.date === "string"
        && typeof value.quantity === "number"
        && ["pending", "confirmed", "cancelled"].includes(value.status)
        && ["hotel", "transport", "travel"].includes(value.category);
}

function updatePageState() {
    loadingMessage.hidden = !loading;
    errorMessage.hidden = !loadError;
    errorMessage.textContent = loadError;
    emptyState.hidden = loading || Boolean(loadError) || bookings.length > 0;
    bookingsList.hidden = loading || Boolean(loadError) || bookings.length === 0;
}

function createTextElement(tagName, className, text) {
    const element = document.createElement(tagName);
    element.className = className;
    element.textContent = text;
    return element;
}

function makeActionButton(label, className, onClick) {
    const button = document.createElement("button");
    button.type = "button";
    button.className = `booking-action ${className}`.trim();
    button.textContent = label;
    button.addEventListener("click", onClick);
    return button;
}

function renderBookings() {
    bookingsList.replaceChildren();

    bookings.forEach((booking) => {
        const card = document.createElement("article");
        card.className = "booking-card";

        const accent = document.createElement("div");
        accent.className = "booking-card-top";
        accent.setAttribute("aria-hidden", "true");
        card.append(accent);

        const content = document.createElement("div");
        content.className = "booking-card-content";

        const heading = document.createElement("div");
        heading.className = "booking-card-heading";

        const titleGroup = document.createElement("div");
        titleGroup.append(
            createTextElement("p", "booking-category", booking.category),
            createTextElement("h2", "", booking.bookingName)
        );

        const status = createTextElement(
            "span",
            `booking-status${booking.status === "confirmed" ? " booking-status-confirmed" : ""}`,
            booking.status
        );
        heading.append(titleGroup, status);
        content.append(heading);

        if (editingReference === booking.reference) {
            const dateForm = document.createElement("form");
            dateForm.className = "booking-date-form";

            const dateInput = document.createElement("input");
            dateInput.className = "booking-date-input";
            dateInput.type = "date";
            dateInput.name = "date";
            dateInput.value = booking.date;
            dateInput.required = true;
            dateInput.setAttribute("aria-label", "New booking date");

            const saveButton = document.createElement("button");
            saveButton.type = "submit";
            saveButton.className = "booking-action booking-save";
            saveButton.textContent = "Save";

            dateForm.append(dateInput, saveButton);
            dateForm.addEventListener("submit", (event) => {
                event.preventDefault();
                void updateDate(booking.reference, dateInput.value);
            });
            content.append(dateForm);
        } else {
            const dateDetail = createTextElement("p", "booking-detail", "");
            dateDetail.append(document.createTextNode("Date: "));
            dateDetail.append(createTextElement("strong", "", booking.date));
            content.append(dateDetail);
        }

        const quantityDetail = createTextElement("p", "booking-detail", "");
        quantityDetail.append(document.createTextNode("Quantity: "));
        quantityDetail.append(createTextElement("strong", "", String(booking.quantity)));
        content.append(
            quantityDetail,
            createTextElement("p", "booking-detail booking-reference", `Reference: ${booking.reference}`)
        );

        if (booking.status === "confirmed") {
            const actions = document.createElement("div");
            actions.className = "booking-actions";
            actions.append(
                makeActionButton("Change date", "", () => {
                    editingReference = booking.reference;
                    renderBookings();
                }),
                makeActionButton("Cancel booking", "booking-action-cancel", () => {
                    void cancelBooking(booking.reference);
                })
            );
            content.append(actions);
        }

        card.append(content);
        bookingsList.append(card);
    });
}

async function loadBookings() {
    loading = true;
    loadError = "";
    updatePageState();

    try {
        const sessionResponse = await fetch(window.travelerApiUrl("/auth/session"), {
            credentials: "include",
            cache: "no-store"
        });
        if (!sessionResponse.ok) {
            throw new Error("Could not verify your account.");
        }
        const session = await sessionResponse.json();
        if (!session.authenticated) {
            window.location.replace("../signin/index.html");
            return;
        }
        if (session.role !== "USER") {
            window.location.replace(session.role === "AGENT"
                ? "../agent/index.html"
                : "../admin/index.html");
            return;
        }

        const response = await fetch(window.travelerApiUrl("/bookings"), {
            credentials: "include",
            cache: "no-store"
        });
        if (!response.ok) {
            throw new Error("Could not load bookings.");
        }

        const result = await response.json();
        if (!result || !Array.isArray(result.bookings) || !result.bookings.every(isBookingRecord)) {
            throw new Error("The bookings response is invalid.");
        }

        bookings = result.bookings.filter((booking) => booking.status !== "pending");
        renderBookings();
    } catch (error) {
        loadError = error instanceof Error ? error.message : "Could not load bookings.";
    } finally {
        loading = false;
        updatePageState();
    }
}

async function updateDate(reference, date) {
    if (!date) {
        return;
    }

    try {
        const response = await fetch(window.travelerApiUrl(`/bookings/${encodeURIComponent(reference)}`), {
            method: "PATCH",
            credentials: "include",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ date })
        });
        if (!response.ok) {
            throw new Error("Could not update the booking date.");
        }

        editingReference = null;
        await loadBookings();
    } catch (error) {
        loadError = error instanceof Error ? error.message : "Could not update the booking date.";
        updatePageState();
    }
}

async function cancelBooking(reference) {
    if (!window.confirm("Cancel this booking?")) {
        return;
    }

    try {
        const response = await fetch(window.travelerApiUrl(`/bookings/${encodeURIComponent(reference)}`), {
            method: "PATCH",
            credentials: "include",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ status: "cancelled" })
        });
        if (!response.ok) {
            throw new Error("Could not cancel the booking.");
        }

        await loadBookings();
    } catch (error) {
        loadError = error instanceof Error ? error.message : "Could not cancel the booking.";
        updatePageState();
    }
}

void loadBookings();

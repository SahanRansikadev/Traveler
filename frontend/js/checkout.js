const checkoutParams = new URLSearchParams(window.location.search);
const checkoutCategory = checkoutParams.get("category") || "";
const checkoutId = checkoutParams.get("id") || "";
const selectedGuests = Number(checkoutParams.get("guests"));
const checkoutLayout = document.getElementById("checkoutLayout");
const checkoutNotFound = document.getElementById("checkoutNotFound");
const checkoutLoadError = document.getElementById("checkoutLoadError");
const checkoutForm = document.getElementById("checkoutForm");
const checkoutError = document.getElementById("checkoutError");
const checkoutSubmit = document.getElementById("checkoutSubmit");

async function initializeCheckout() {
    let catalog;
    try {
        catalog = await window.loadTravelerCatalog();
    } catch (error) {
        checkoutLoadError.textContent = error instanceof Error ? error.message : "Could not load this service.";
        checkoutLoadError.hidden = false;
        return;
    }

    const checkoutBooking = (catalog[checkoutCategory] || []).find((item) => item.id === checkoutId);
    checkoutLoadError.hidden = true;
    if (!checkoutBooking) {
        checkoutLayout.hidden = true;
        checkoutNotFound.hidden = false;
        return;
    }

    const quantityLabel = checkoutCategory === "hotel"
        ? "Nights"
        : checkoutCategory === "transport" ? "Passengers" : "Guests";
    document.title = `Checkout | ${checkoutBooking.name}`;
    document.getElementById("checkoutItemName").textContent = checkoutBooking.name;
    document.getElementById("checkoutItemLocation").textContent = checkoutBooking.location;
    document.getElementById("checkoutItemImage").src = checkoutBooking.image;
    document.getElementById("checkoutItemImage").alt = checkoutBooking.name;
    document.getElementById("checkoutPrice").textContent = checkoutBooking.price;
    document.getElementById("checkoutDateLabel").textContent =
        checkoutCategory === "hotel" ? "Check-in date" : "Travel date";
    document.getElementById("checkoutQuantityLabel").textContent = quantityLabel;

    const backLink = document.getElementById("checkoutBack");
    const detailParams = new URLSearchParams({ category: checkoutCategory, id: checkoutId });
    ["country", "location", "guests", "date"].forEach((key) => {
        const value = checkoutParams.get(key);
        if (value) {
            detailParams.set(key, value);
        }
    });
    backLink.href = `../booking/details/index.html?${detailParams.toString()}`;
    checkoutLayout.hidden = false;
    checkoutNotFound.hidden = true;

    const dateInput = checkoutForm.elements.date;
    const quantityInput = checkoutForm.elements.quantity;
    if (Number.isInteger(selectedGuests) && selectedGuests >= 1 && selectedGuests <= 10) {
        quantityInput.value = String(selectedGuests);
    }
    const today = new Date();
    dateInput.min = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, "0")}-${String(today.getDate()).padStart(2, "0")}`;
    const requestedDate = checkoutParams.get("date") || "";
    if (/^\d{4}-\d{2}-\d{2}$/.test(requestedDate) && requestedDate >= dateInput.min) {
        dateInput.value = requestedDate;
    }

    checkoutForm.addEventListener("submit", async (event) => {
        event.preventDefault();
        checkoutError.hidden = true;
        checkoutSubmit.disabled = true;
        checkoutSubmit.textContent = "Continuing...";

        const formData = new FormData(checkoutForm);
        const payload = {
            category: checkoutCategory,
            bookingId: checkoutId,
            name: String(formData.get("name") || ""),
            email: String(formData.get("email") || ""),
            phone: String(formData.get("phone") || ""),
            date: String(formData.get("date") || ""),
            quantity: Number(formData.get("quantity") || 1),
            notes: String(formData.get("notes") || "")
        };

        try {
            const response = await fetch(window.travelerApiUrl("/bookings"), {
                method: "POST",
                credentials: "include",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(payload)
            });
            const result = await response.json();
            if (!response.ok) {
                throw new Error(result.detail || result.message || result.error || "Unable to submit your request.");
            }
            if (!result.reference) {
                throw new Error("The booking response did not include a reference.");
            }

            window.location.assign(
                `../transaction/card/index.html?category=${encodeURIComponent(checkoutCategory)}&id=${encodeURIComponent(checkoutId)}&reference=${encodeURIComponent(String(result.reference))}`
            );
        } catch (error) {
            checkoutError.textContent = error instanceof Error ? error.message : "Unable to submit your request.";
            checkoutError.hidden = false;
            checkoutSubmit.disabled = false;
            checkoutSubmit.textContent = "Continue to card payment";
        }
    });
}

void initializeCheckout();

const paymentParams = new URLSearchParams(window.location.search);
const paymentCategory = paymentParams.get("category") || "";
const paymentId = paymentParams.get("id") || "";
const paymentReference = paymentParams.get("reference") || "";
const paymentLayout = document.getElementById("paymentLayout");
const paymentNotFound = document.getElementById("paymentNotFound");
const paymentLoadError = document.getElementById("paymentLoadError");
const paymentForm = document.getElementById("paymentForm");
const paymentError = document.getElementById("paymentError");
const paymentSubmit = document.getElementById("paymentSubmit");
const cardName = document.getElementById("cardName");
const cardNumber = document.getElementById("cardNumber");
const cardExpiry = document.getElementById("cardExpiry");
const cardCvv = document.getElementById("cardCvv");

async function initializePayment() {
    let catalog;
    try {
        catalog = await window.loadTravelerCatalog();
    } catch (error) {
        paymentLoadError.textContent = error instanceof Error ? error.message : "Could not load this service.";
        paymentLoadError.hidden = false;
        return;
    }

    const paymentBooking = (catalog[paymentCategory] || []).find((item) => item.id === paymentId);
    paymentLoadError.hidden = true;
    if (!paymentBooking) {
        paymentLayout.hidden = true;
        paymentNotFound.hidden = false;
        return;
    }

    document.title = `Card payment | ${paymentBooking.name}`;
    document.getElementById("paymentItemName").textContent = paymentBooking.name;
    document.getElementById("paymentItemLocation").textContent = paymentBooking.location;
    document.getElementById("paymentItemImage").src = paymentBooking.image;
    document.getElementById("paymentItemImage").alt = paymentBooking.name;
    document.getElementById("paymentPrice").textContent = paymentBooking.price;
    document.getElementById("paymentReference").textContent =
        paymentReference ? `Reference: ${paymentReference}` : "";
    document.getElementById("paymentBack").href =
        `../../checkout/index.html?category=${encodeURIComponent(paymentCategory)}&id=${encodeURIComponent(paymentId)}`;
    paymentLayout.hidden = false;
    paymentNotFound.hidden = true;

    cardName.addEventListener("input", () => {
        document.getElementById("cardPreviewName").textContent = cardName.value.trim() || "YOUR NAME";
    });
    cardNumber.addEventListener("input", () => {
        const digits = cardNumber.value.replace(/\D/g, "").slice(0, 16);
        cardNumber.value = digits.replace(/(.{4})/g, "$1 ").trim();
        document.getElementById("cardPreviewNumber").textContent =
            cardNumber.value || "4242 4242 4242 4242";
    });
    cardExpiry.addEventListener("input", () => {
        const digits = cardExpiry.value.replace(/\D/g, "").slice(0, 4);
        cardExpiry.value = digits.length > 2 ? `${digits.slice(0, 2)}/${digits.slice(2)}` : digits;
        document.getElementById("cardPreviewExpiry").textContent = cardExpiry.value || "12/30";
    });
    cardCvv.addEventListener("input", () => {
        cardCvv.value = cardCvv.value.replace(/\D/g, "").slice(0, 3);
    });

    paymentForm.addEventListener("submit", async (event) => {
        event.preventDefault();
        paymentError.hidden = true;

        if (cardName.value.trim().length < 2) {
            paymentError.textContent = "Enter a cardholder name.";
            paymentError.hidden = false;
            return;
        }
        if (cardNumber.value.replace(/\D/g, "") !== "4242424242424242") {
            paymentError.textContent = "Use card number: 4242 4242 4242 4242.";
            paymentError.hidden = false;
            return;
        }
        if (cardExpiry.value !== "12/30") {
            paymentError.textContent = "Use expiry: 12/30.";
            paymentError.hidden = false;
            return;
        }
        if (cardCvv.value !== "123") {
            paymentError.textContent = "Use CVV: 123.";
            paymentError.hidden = false;
            return;
        }
        if (!paymentReference) {
            paymentError.textContent = "Missing booking reference.";
            paymentError.hidden = false;
            return;
        }

        paymentSubmit.disabled = true;
        paymentSubmit.textContent = "Confirming...";
        try {
            const response = await fetch(window.travelerApiUrl(`/bookings/${encodeURIComponent(paymentReference)}`), {
                method: "PATCH",
                credentials: "include",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ status: "confirmed" })
            });
            if (!response.ok) {
                throw new Error("Could not confirm the booking.");
            }

            window.location.assign("../../booking/index.html");
        } catch (error) {
            paymentError.textContent = error instanceof Error ? error.message : "Could not confirm the booking.";
            paymentError.hidden = false;
            paymentSubmit.disabled = false;
            paymentSubmit.textContent = "Confirm payment";
        }
    });
}

void initializePayment();

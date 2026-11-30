const params = new URLSearchParams(window.location.search);
const category = params.get("category") || "";
const id = params.get("id") || "";
const destinationParams = new URLSearchParams();
["country", "location", "guests"].forEach((key) => {
    const value = params.get(key);
    if (value) {
        destinationParams.set(key, value);
    }
});
const booking = (window.travelerCatalog[category] || []).find((item) => item.id === id);
const details = document.getElementById("bookingDetails");
const notFound = document.getElementById("bookingNotFound");
const bookingDate = document.getElementById("bookingDate");
const checkoutLink = document.getElementById("checkoutLink");

function getLocalDateString(date) {
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
}

if (booking) {
    document.title = `${booking.name} | Traveler`;
    document.getElementById("bookingName").textContent = booking.name;
    document.getElementById("bookingLocation").textContent = booking.location;
    document.getElementById("bookingDescription").textContent = booking.description;
    const bookingImage = document.getElementById("bookingImage");
    bookingImage.src = booking.image;
    bookingImage.alt = booking.name;
    document.getElementById("bookingPrice").textContent = booking.price;
    document.getElementById("bookingRating").textContent = `★ ${booking.rating}`;
    const facilitiesList = document.getElementById("bookingFacilities");
    booking.facilities.forEach((facility) => {
        const facilityItem = document.createElement("li");
        facilityItem.textContent = facility;
        facilitiesList.append(facilityItem);
    });

    bookingDate.min = getLocalDateString(new Date());
    const requestedDate = params.get("date") || "";
    if (/^\d{4}-\d{2}-\d{2}$/.test(requestedDate) && requestedDate >= bookingDate.min) {
        bookingDate.value = requestedDate;
    }

    destinationParams.set("category", category);
    destinationParams.set("id", id);
    checkoutLink.addEventListener("click", (event) => {
        if (!bookingDate.reportValidity()) {
            event.preventDefault();
            return;
        }

        destinationParams.set("date", bookingDate.value);
        checkoutLink.href = `../../checkout/index.html?${destinationParams.toString()}`;
    });
    details.hidden = false;
    notFound.hidden = true;
} else {
    details.hidden = true;
    notFound.hidden = false;
}

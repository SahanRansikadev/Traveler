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

if (booking) {
    document.title = `${booking.name} | Traveler`;
    document.getElementById("bookingName").textContent = booking.name;
    document.getElementById("bookingLocation").textContent = booking.location;
    document.getElementById("bookingDescription").textContent = booking.description;
    document.getElementById("bookingImage").src = booking.image;
    document.getElementById("bookingImage").alt = booking.name;
    document.getElementById("bookingPrice").textContent = booking.price;
    document.getElementById("bookingRating").textContent = `★ ${booking.rating}`;
    destinationParams.set("category", category);
    destinationParams.set("id", id);
    document.getElementById("checkoutLink").href =
        `../../checkout/index.html?${destinationParams.toString()}`;
    details.hidden = false;
    notFound.hidden = true;
} else {
    details.hidden = true;
    notFound.hidden = false;
}

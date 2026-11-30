const catalogRoot = document.getElementById("catalogRoot");
const category = catalogRoot.dataset.category;
let catalog = [];
const searchInput = document.getElementById("catalogSearch");
const results = document.getElementById("catalogResults");
const emptyMessage = document.getElementById("catalogEmpty");
const params = new URLSearchParams(window.location.search);
const countryFilter = params.get("country") || "";
const locationFilter = params.get("location") || "";
const guestCount = params.get("guests") || "";
const destinationSummary = document.getElementById("catalogDestination");

if (destinationSummary && (countryFilter || locationFilter)) {
    destinationSummary.textContent =
        `Showing ${catalogRoot.dataset.itemLabel} for ${[locationFilter, countryFilter].filter(Boolean).join(", ")}.`;
}

function renderCatalog() {
    const query = searchInput.value.trim().toLowerCase();
    const matches = catalog.filter((item) => {
        const matchesSearch = `${item.name} ${item.location}`.toLowerCase().includes(query);
        const matchesCountry = !countryFilter || item.country === countryFilter;
        const matchesLocation = !locationFilter
            || item.location.toLowerCase().includes(locationFilter.toLowerCase());
        return matchesSearch && matchesCountry && matchesLocation;
    });

    results.replaceChildren();
    emptyMessage.hidden = matches.length > 0;
    const destination = [locationFilter, countryFilter].filter(Boolean).join(", ");
    const searchTerm = searchInput.value.trim();
    const filters = [destination, searchTerm ? `"${searchTerm}"` : ""].filter(Boolean).join(" matching ");
    emptyMessage.textContent = filters
        ? `No ${catalogRoot.dataset.itemLabel} found for ${filters}.`
        : `No ${catalogRoot.dataset.itemLabel} are available right now.`;

    matches.forEach((item) => {
        const card = document.createElement("article");
        card.className = "catalog-card";

        const image = document.createElement("img");
        image.src = item.image;
        image.alt = item.name;
        image.loading = "lazy";

        const content = document.createElement("div");
        content.className = "catalog-card-content";

        const heading = document.createElement("div");
        heading.className = "catalog-card-heading";

        const text = document.createElement("div");
        const name = document.createElement("h2");
        name.textContent = item.name;
        const location = document.createElement("p");
        location.className = "catalog-location";
        location.textContent = item.location;
        text.append(name, location);

        const rating = document.createElement("span");
        rating.className = "catalog-rating";
        rating.textContent = `★ ${item.rating}`;
        heading.append(text, rating);

        const footer = document.createElement("div");
        footer.className = "catalog-card-footer";

        const price = document.createElement("p");
        price.className = "catalog-price";
        price.append(document.createTextNode(item.price));
        const unit = document.createElement("small");
        unit.textContent = category === "hotel" ? " / night" : category === "transport" ? " / trip" : " / package";
        price.append(unit);

        const link = document.createElement("a");
        link.className = "catalog-book-link";
        const bookingParams = new URLSearchParams({ category, id: item.id });
        if (countryFilter) {
            bookingParams.set("country", countryFilter);
        }
        if (locationFilter) {
            bookingParams.set("location", locationFilter);
        }
        if (guestCount) {
            bookingParams.set("guests", guestCount);
        }
        link.href = `../booking/details/index.html?${bookingParams.toString()}`;
        link.textContent = "Booking";

        footer.append(price, link);
        content.append(heading, footer);
        card.append(image, content);
        results.append(card);
    });
}

async function loadCatalog() {
    try {
        const services = await window.loadTravelerCatalog();
        catalog = services[category] || [];
        renderCatalog();
    } catch (error) {
        results.replaceChildren();
        emptyMessage.hidden = false;
        emptyMessage.textContent = error instanceof Error
            ? error.message
            : "Could not load the service catalog.";
    }
}

searchInput.addEventListener("input", renderCatalog);
document.getElementById("catalogSearchForm").addEventListener("submit", (event) => {
    event.preventDefault();
    searchInput.value = searchInput.value.trim();
    renderCatalog();
});

void loadCatalog();

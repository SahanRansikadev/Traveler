const countryLocations = {
    "Sri Lanka": ["Colombo", "Kandy", "Ella", "Galle", "Sigiriya"],
    India: ["Delhi", "Mumbai", "Bengaluru", "Chennai", "Jaipur"],
    "United States": ["New York", "Los Angeles", "Chicago", "San Francisco", "Miami"],
    "United Kingdom": ["London", "Edinburgh", "Manchester", "Liverpool", "Birmingham"],
    Australia: ["Sydney", "Melbourne", "Brisbane", "Perth", "Adelaide"]
};

const plannerForm = document.getElementById("planBookingForm");
const countrySelect = document.getElementById("destinationCountry");
const locationSelect = document.getElementById("destinationLocation");
const plannerError = document.getElementById("plannerError");

countrySelect.addEventListener("change", () => {
    locationSelect.replaceChildren();

    const placeholder = document.createElement("option");
    placeholder.value = "";
    placeholder.textContent = "Select a location";
    placeholder.disabled = true;
    placeholder.selected = true;
    locationSelect.append(placeholder);

    (countryLocations[countrySelect.value] || []).forEach((location) => {
        const option = document.createElement("option");
        option.value = location;
        option.textContent = location;
        locationSelect.append(option);
    });

    locationSelect.disabled = locationSelect.options.length === 1;
});

plannerForm.addEventListener("submit", (event) => {
    event.preventDefault();
    plannerError.hidden = true;

    const formData = new FormData(plannerForm);
    const plannerType = String(formData.get("type") || "");
    const country = String(formData.get("country") || "");
    const location = String(formData.get("location") || "");
    const guests = String(formData.get("guests") || "");

    if (!["hotel", "transport", "travel"].includes(plannerType)
        || !countryLocations[country]
        || !countryLocations[country].includes(location)
        || !/^(?:[1-9]|10)$/.test(guests)) {
        plannerError.textContent = "Choose a planner type, country, location, and guest count.";
        plannerError.hidden = false;
        return;
    }

    const destinations = {
        hotel: "../hotel-booking/index.html",
        transport: "../transport-booking/index.html",
        travel: "../travel-booking/index.html"
    };
    const query = new URLSearchParams({ country, location, guests });
    window.location.assign(`${destinations[plannerType]}?${query.toString()}`);
});

const authApiUrl = window.TRAVELER_API_BASE_URL ||
    `${window.location.protocol}//${window.location.hostname || "localhost"}:8080/api/auth`;

fetch(`${authApiUrl}/session`, { credentials: "include" })
    .then((response) => {
        if (!response.ok) {
            throw new Error("Unable to verify your sign-in session.");
        }
        return response.json();
    })
    .then((session) => {
        if (!session.authenticated) {
            const redirect = encodeURIComponent("../plan-booking/index.html");
            window.location.replace(`../signin/index.html?redirect=${redirect}`);
        }
    })
    .catch((error) => {
        console.error("Could not verify the planner session.", error);
        plannerError.textContent = "Could not verify your sign-in. Please refresh and try again.";
        plannerError.hidden = false;
        plannerForm.querySelector("button[type='submit']").disabled = true;
    });

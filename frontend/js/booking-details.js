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
const details = document.getElementById("bookingDetails");
const notFound = document.getElementById("bookingNotFound");
const loadError = document.getElementById("bookingLoadError");
const bookingDate = document.getElementById("bookingDate");
const checkoutLink = document.getElementById("checkoutLink");
const calendarMonth = document.getElementById("calendarMonth");
const calendarDays = document.getElementById("calendarDays");
const calendarPrevious = document.getElementById("calendarPrevious");
const calendarNext = document.getElementById("calendarNext");
const calendarSelectionMessage = document.getElementById("calendarSelectionMessage");

function getLocalDateString(date) {
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
}

function parseLocalDate(value) {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) {
        return null;
    }

    const [year, month, day] = value.split("-").map(Number);
    const date = new Date(year, month - 1, day);
    return getLocalDateString(date) === value ? date : null;
}

async function initializeBookingDetails() {
    let catalog;
    try {
        catalog = await window.loadTravelerCatalog();
    } catch (error) {
        loadError.textContent = error instanceof Error ? error.message : "Could not load this service.";
        loadError.hidden = false;
        return;
    }

    const booking = (catalog[category] || []).find((item) => item.id === id);
    loadError.hidden = true;
    if (!booking) {
        details.hidden = true;
        notFound.hidden = false;
        return;
    }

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
    const today = parseLocalDate(bookingDate.min);
    let visibleMonth = new Date(today.getFullYear(), today.getMonth(), 1);
    let selectedDate = "";
    const requestedDate = params.get("date") || "";
    const requestedDateValue = parseLocalDate(requestedDate);
    if (requestedDateValue && requestedDate >= bookingDate.min) {
        selectedDate = requestedDate;
        bookingDate.value = requestedDate;
        visibleMonth = new Date(requestedDateValue.getFullYear(), requestedDateValue.getMonth(), 1);
        calendarSelectionMessage.textContent =
            `Selected ${new Intl.DateTimeFormat("en", { dateStyle: "long" }).format(requestedDateValue)}.`;
    }

    function renderCalendar() {
        const year = visibleMonth.getFullYear();
        const month = visibleMonth.getMonth();
        const daysInMonth = new Date(year, month + 1, 0).getDate();
        const firstWeekday = new Date(year, month, 1).getDay();
        const currentMonth = new Date(today.getFullYear(), today.getMonth(), 1);

        calendarMonth.textContent =
            new Intl.DateTimeFormat("en", { month: "long", year: "numeric" }).format(visibleMonth);
        calendarPrevious.disabled = visibleMonth <= currentMonth;
        calendarDays.replaceChildren();

        for (let blank = 0; blank < firstWeekday; blank += 1) {
            const spacer = document.createElement("span");
            spacer.className = "calendar-day-spacer";
            spacer.setAttribute("aria-hidden", "true");
            calendarDays.append(spacer);
        }

        for (let day = 1; day <= daysInMonth; day += 1) {
            const date = new Date(year, month, day);
            const dateValue = getLocalDateString(date);
            const dayButton = document.createElement("button");
            dayButton.className = "calendar-day";
            dayButton.type = "button";
            dayButton.textContent = String(day);
            dayButton.setAttribute("aria-label", new Intl.DateTimeFormat("en", {
                dateStyle: "full"
            }).format(date));
            dayButton.setAttribute("aria-pressed", String(dateValue === selectedDate));
            dayButton.disabled = date < today;
            dayButton.addEventListener("click", () => {
                selectedDate = dateValue;
                bookingDate.value = dateValue;
                calendarSelectionMessage.textContent =
                    `Selected ${new Intl.DateTimeFormat("en", { dateStyle: "long" }).format(date)}.`;
                calendarDays.querySelectorAll('[aria-pressed="true"]').forEach((selectedButton) => {
                    selectedButton.setAttribute("aria-pressed", "false");
                });
                dayButton.setAttribute("aria-pressed", "true");
            });
            calendarDays.append(dayButton);
        }
    }

    calendarPrevious.addEventListener("click", () => {
        visibleMonth = new Date(visibleMonth.getFullYear(), visibleMonth.getMonth() - 1, 1);
        renderCalendar();
    });
    calendarNext.addEventListener("click", () => {
        visibleMonth = new Date(visibleMonth.getFullYear(), visibleMonth.getMonth() + 1, 1);
        renderCalendar();
    });
    renderCalendar();

    destinationParams.set("category", category);
    destinationParams.set("id", id);
    checkoutLink.addEventListener("click", (event) => {
        if (!selectedDate) {
            event.preventDefault();
            calendarSelectionMessage.textContent = "Please select a date from the calendar before continuing.";
            calendarDays.focus();
            return;
        }

        destinationParams.set("date", selectedDate);
        checkoutLink.href = `../../checkout/index.html?${destinationParams.toString()}`;
    });
    details.hidden = false;
    notFound.hidden = true;
}

void initializeBookingDetails();

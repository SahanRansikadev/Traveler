const adminDashboard = document.getElementById("adminDashboard");
const adminAccessMessage = document.getElementById("adminAccessMessage");
const adminError = document.getElementById("adminError");
const adminUserName = document.getElementById("adminUserName");
const adminBookingsList = document.getElementById("adminAllBookings");
const adminDayBookings = document.getElementById("adminDayBookings");
const adminServicesList = document.getElementById("adminServices");
const adminUsersList = document.getElementById("adminUsers");
const serviceForm = document.getElementById("serviceForm");
const serviceFormError = document.getElementById("serviceFormError");
const agencyForm = document.getElementById("agencyForm");
const agencyFormError = document.getElementById("agencyFormError");
const adminAgenciesList = document.getElementById("adminAgencies");
const adminServiceRequestsList = document.getElementById("adminServiceRequests");

let bookings = [];
let services = [];
let agencies = [];
let serviceRequests = [];
let users = [];
let editingServiceId = "";
let editingAgencyId = "";
let selectedCalendarDate = getLocalDateString(new Date());
let visibleCalendarMonth = new Date();
visibleCalendarMonth.setDate(1);

function getLocalDateString(date) {
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
}

function showError(message) {
    adminError.textContent = message;
    adminError.hidden = false;
}

function clearError() {
    adminError.textContent = "";
    adminError.hidden = true;
}

async function request(path, options) {
    const response = await fetch(window.travelerApiUrl(path), {
        credentials: "include",
        ...options,
        headers: options && options.headers ? options.headers : {}
    });
    const result = response.status === 204 ? null : await response.json();
    if (!response.ok) {
        throw new Error(result && (result.detail || result.message || result.error)
            ? result.detail || result.message || result.error
            : "The request could not be completed.");
    }
    return result;
}

function setActiveView(viewName) {
    document.querySelectorAll(".admin-tab").forEach((tab) => {
        const selected = tab.dataset.view === viewName;
        tab.setAttribute("aria-selected", String(selected));
    });
    document.querySelectorAll(".admin-view").forEach((view) => {
        view.hidden = view.id !== `view-${viewName}`;
    });
}

function updateStats() {
    document.getElementById("totalBookings").textContent = String(bookings.length);
    document.getElementById("hotelBookings").textContent =
        String(bookings.filter((booking) => booking.category === "hotel").length);
    document.getElementById("transportBookings").textContent =
        String(bookings.filter((booking) => booking.category === "transport").length);
    document.getElementById("travelBookings").textContent =
        String(bookings.filter((booking) => booking.category === "travel").length);
}

function formatBookingDate(value) {
    const [year, month, day] = value.split("-").map(Number);
    return new Intl.DateTimeFormat("en", { dateStyle: "medium" })
        .format(new Date(year, month - 1, day));
}

function formatBookedAt(value) {
    const date = new Date(value);
    return Number.isNaN(date.getTime())
        ? "Time unavailable"
        : new Intl.DateTimeFormat("en", { dateStyle: "medium", timeStyle: "short" }).format(date);
}

function createTextElement(tagName, className, text) {
    const element = document.createElement(tagName);
    element.className = className;
    element.textContent = text;
    return element;
}

function createBookingCard(booking, allowManagement) {
    const card = document.createElement("article");
    card.className = "admin-booking-card";

    const heading = document.createElement("div");
    heading.className = "admin-booking-heading";
    const title = document.createElement("div");
    title.append(
        createTextElement("p", "admin-booking-type", booking.category),
        createTextElement("h3", "", booking.bookingName)
    );
    const status = createTextElement("span", "booking-status", booking.status);
    heading.append(title, status);

    const meta = document.createElement("div");
    meta.className = "admin-booking-meta";
    [
        ["Booking date", formatBookingDate(booking.date)],
        ["Booked at", formatBookedAt(booking.bookedAt)],
        ["Booked by", `${booking.userName} (${booking.userEmail})`],
        ["Guest", `${booking.name} (${booking.email})`],
        ["Quantity", String(booking.quantity)],
        ["Reference", booking.reference]
    ].forEach(([label, value]) => {
        const row = document.createElement("p");
        row.append(document.createTextNode(`${label}: `));
        row.append(createTextElement("strong", "", value));
        meta.append(row);
    });

    card.append(heading, meta);

    if (allowManagement) {
        const form = document.createElement("form");
        form.className = "admin-booking-controls";

        const dateLabel = document.createElement("label");
        dateLabel.textContent = "Booking date";
        const dateInput = document.createElement("input");
        dateInput.type = "date";
        dateInput.name = "date";
        dateInput.value = booking.date;
        dateInput.required = true;
        dateLabel.append(dateInput);

        const statusLabel = document.createElement("label");
        statusLabel.textContent = "Status";
        const statusSelect = document.createElement("select");
        ["pending", "confirmed", "cancelled"].forEach((value) => {
            const option = document.createElement("option");
            option.value = value;
            option.textContent = value;
            option.selected = value === booking.status;
            statusSelect.append(option);
        });
        statusLabel.append(statusSelect);

        const saveButton = document.createElement("button");
        saveButton.className = "admin-primary-button";
        saveButton.type = "submit";
        saveButton.textContent = "Save changes";
        form.append(dateLabel, statusLabel, saveButton);
        form.addEventListener("submit", async (event) => {
            event.preventDefault();
            saveButton.disabled = true;
            try {
                await request(`/admin/bookings/${encodeURIComponent(booking.reference)}`, {
                    method: "PATCH",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ date: dateInput.value, status: statusSelect.value })
                });
                await loadBookings();
            } catch (error) {
                showError(error instanceof Error ? error.message : "Could not update the booking.");
                saveButton.disabled = false;
            }
        });

        const deleteButton = document.createElement("button");
        deleteButton.className = "admin-danger-button";
        deleteButton.type = "button";
        deleteButton.textContent = "Delete booking";
        deleteButton.addEventListener("click", async () => {
            if (!window.confirm(`Delete booking ${booking.reference}?`)) {
                return;
            }
            deleteButton.disabled = true;
            try {
                await request(`/admin/bookings/${encodeURIComponent(booking.reference)}`, {
                    method: "DELETE"
                });
                await loadBookings();
            } catch (error) {
                showError(error instanceof Error ? error.message : "Could not delete the booking.");
                deleteButton.disabled = false;
            }
        });

        const actions = document.createElement("div");
        actions.className = "admin-booking-actions";
        actions.append(form, deleteButton);
        card.append(actions);
    }

    return card;
}

function renderCalendar() {
    const monthTitle = document.getElementById("adminCalendarMonth");
    const daysContainer = document.getElementById("adminCalendarDays");
    const year = visibleCalendarMonth.getFullYear();
    const month = visibleCalendarMonth.getMonth();
    const firstWeekday = new Date(year, month, 1).getDay();
    const daysInMonth = new Date(year, month + 1, 0).getDate();
    const counts = new Map();
    bookings.forEach((booking) => {
        counts.set(booking.date, (counts.get(booking.date) || 0) + 1);
    });

    monthTitle.textContent =
        new Intl.DateTimeFormat("en", { month: "long", year: "numeric" }).format(visibleCalendarMonth);
    daysContainer.replaceChildren();

    for (let blank = 0; blank < firstWeekday; blank += 1) {
        const spacer = document.createElement("span");
        spacer.className = "admin-calendar-spacer";
        spacer.setAttribute("aria-hidden", "true");
        daysContainer.append(spacer);
    }

    for (let day = 1; day <= daysInMonth; day += 1) {
        const date = new Date(year, month, day);
        const dateValue = getLocalDateString(date);
        const count = counts.get(dateValue) || 0;
        const button = document.createElement("button");
        button.type = "button";
        button.className = `admin-calendar-day${count ? " has-bookings" : ""}`;
        button.textContent = String(day);
        button.dataset.date = dateValue;
        button.setAttribute("aria-pressed", String(dateValue === selectedCalendarDate));
        button.setAttribute("aria-label", count
            ? `${formatBookingDate(dateValue)}: ${count} booking${count === 1 ? "" : "s"}`
            : formatBookingDate(dateValue));
        button.addEventListener("click", () => {
            selectedCalendarDate = dateValue;
            renderCalendar();
            renderSelectedDay();
            daysContainer.querySelector(`[data-date="${dateValue}"]`).focus();
        });
        daysContainer.append(button);
    }

}

function renderSelectedDay() {
    const selectedBookings = bookings.filter((booking) => booking.date === selectedCalendarDate);
    document.getElementById("adminSelectedDate").textContent =
        `Bookings on ${formatBookingDate(selectedCalendarDate)}`;
    document.getElementById("adminDayEmpty").hidden = selectedBookings.length > 0;
    document.getElementById("adminDayEmpty").textContent = selectedBookings.length
        ? ""
        : "No bookings for this day.";
    adminDayBookings.replaceChildren();
    selectedBookings.forEach((booking) => {
        adminDayBookings.append(createBookingCard(booking, false));
    });
}

function renderBookings() {
    adminBookingsList.replaceChildren();
    document.getElementById("adminBookingsEmpty").hidden = bookings.length > 0;
    bookings.forEach((booking) => {
        adminBookingsList.append(createBookingCard(booking, true));
    });
    updateStats();
    renderCalendar();
    renderSelectedDay();
}

async function loadBookings() {
    const result = await request("/admin/bookings", { cache: "no-store" });
    if (!result || !Array.isArray(result.bookings)) {
        throw new Error("The bookings response is invalid.");
    }
    bookings = result.bookings;
    renderBookings();
}

function resetServiceForm() {
    editingServiceId = "";
    serviceForm.reset();
    document.getElementById("serviceCountry").value = "Sri Lanka";
    document.getElementById("serviceRating").value = "5";
    document.getElementById("serviceFormTitle").textContent = "Add a service";
    document.getElementById("serviceSaveButton").textContent = "Add service";
    document.getElementById("serviceCancelEdit").hidden = true;
    serviceFormError.hidden = true;
}

function editService(service) {
    editingServiceId = service.id;
    document.getElementById("serviceCategory").value = service.category;
    document.getElementById("serviceName").value = service.name;
    document.getElementById("serviceCountry").value = service.country;
    document.getElementById("serviceLocation").value = service.location;
    document.getElementById("serviceRating").value = service.rating;
    document.getElementById("servicePrice").value = service.price;
    document.getElementById("serviceImage").value = service.image;
    document.getElementById("serviceDescription").value = service.description;
    document.getElementById("serviceFacilities").value = service.facilities.join("\n");
    document.getElementById("serviceFormTitle").textContent = "Update service";
    document.getElementById("serviceSaveButton").textContent = "Save service";
    document.getElementById("serviceCancelEdit").hidden = false;
    serviceForm.scrollIntoView({ behavior: "smooth", block: "start" });
}

function renderServices() {
    adminServicesList.replaceChildren();
    if (services.length === 0) {
        adminServicesList.append(createTextElement("p", "admin-muted", "No services are available."));
        return;
    }

    services.forEach((service) => {
        const card = document.createElement("article");
        card.className = "admin-service-card";
        const heading = document.createElement("div");
        heading.className = "admin-card-heading";
        heading.append(
            createTextElement("h3", "", service.name),
            createTextElement("span", "admin-booking-type", service.category)
        );
        card.append(
            heading,
            createTextElement("p", "", service.location),
            createTextElement("p", "admin-service-price", service.price),
            createTextElement("p", "", service.description),
            createTextElement("p", "admin-service-facilities", service.facilities.join(" · "))
        );

        const actions = document.createElement("div");
        actions.className = "admin-form-actions";
        const editButton = document.createElement("button");
        editButton.type = "button";
        editButton.className = "admin-secondary-button";
        editButton.textContent = "Edit";
        editButton.addEventListener("click", () => editService(service));
        const deleteButton = document.createElement("button");
        deleteButton.type = "button";
        deleteButton.className = "admin-danger-button";
        deleteButton.textContent = "Delete";
        deleteButton.addEventListener("click", async () => {
            if (!window.confirm(`Delete ${service.name}?`)) {
                return;
            }
            deleteButton.disabled = true;
            try {
                await request(`/admin/services/${encodeURIComponent(service.id)}`, { method: "DELETE" });
                await loadServices();
            } catch (error) {
                showError(error instanceof Error ? error.message : "Could not delete the service.");
                deleteButton.disabled = false;
            }
        });
        actions.append(editButton, deleteButton);
        card.append(actions);
        adminServicesList.append(card);
    });
}

async function loadServices() {
    const result = await request("/services", { cache: "no-store" });
    if (!result || !Array.isArray(result.services)) {
        throw new Error("The services response is invalid.");
    }
    services = result.services;
    renderServices();
}

function renderUsers() {
    adminUsersList.replaceChildren();
    document.getElementById("adminUsersEmpty").hidden = users.length > 0;
    users.forEach((user) => {
        const card = document.createElement("article");
        card.className = "admin-user-card";
        const details = document.createElement("div");
        details.append(
            createTextElement("h3", "", user.name),
            createTextElement("p", "", user.email)
        );
        const roleSelect = document.createElement("select");
        roleSelect.setAttribute("aria-label", `Role for ${user.name}`);
        ["USER", "AGENT", "ADMIN"].forEach((role) => {
            const option = document.createElement("option");
            option.value = role;
            option.textContent = role;
            option.selected = user.role === role;
            roleSelect.append(option);
        });
        const saveButton = document.createElement("button");
        saveButton.type = "button";
        saveButton.className = "admin-primary-button";
        saveButton.textContent = "Save role";
        saveButton.disabled = true;
        const updateSaveState = () => {
            saveButton.disabled = roleSelect.value === user.role;
        };
        roleSelect.addEventListener("change", updateSaveState);
        saveButton.addEventListener("click", async () => {
            saveButton.disabled = true;
            try {
                await request(`/admin/users/${user.id}/role`, {
                    method: "PATCH",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ role: roleSelect.value })
                });
                await loadUsers();
                await loadAgencies();
            } catch (error) {
                showError(error instanceof Error ? error.message : "Could not update the user role.");
                saveButton.disabled = false;
            }
        });
        const deleteButton = document.createElement("button");
        deleteButton.type = "button";
        deleteButton.className = "admin-danger-button";
        deleteButton.textContent = "Delete user";
        deleteButton.addEventListener("click", async () => {
            if (!window.confirm(`Delete ${user.name}? Their booking history will also be deleted.`)) {
                return;
            }
            deleteButton.disabled = true;
            try {
                await request(`/admin/users/${user.id}`, { method: "DELETE" });
                await loadUsers();
                await loadAgencies();
            } catch (error) {
                showError(error instanceof Error ? error.message : "Could not delete the user.");
                deleteButton.disabled = false;
            }
        });
        card.append(details, roleSelect, saveButton, deleteButton);
        adminUsersList.append(card);
    });
}

async function loadUsers() {
    const result = await request("/admin/users", { cache: "no-store" });
    if (!result || !Array.isArray(result.users)) {
        throw new Error("The users response is invalid.");
    }
    users = result.users;
    renderUsers();
    renderAgencyAgentOptions();
}

function renderAgencyAgentOptions(selectedAgentId) {
    const agentSelect = document.getElementById("agencyAgent");
    agentSelect.required = !editingAgencyId;
    const currentAgentId = selectedAgentId === undefined ? agentSelect.value : selectedAgentId;
    const assignedToOtherAgency = new Set(agencies
        .filter((agency) => String(agency.id) !== String(editingAgencyId))
        .map((agency) => agency.agentUserId)
        .filter((id) => id !== null)
        .map(String));
    const availableAgents = users.filter((user) =>
        user.role === "AGENT" && !assignedToOtherAgency.has(String(user.id))
    );

    agentSelect.replaceChildren();
    const placeholder = document.createElement("option");
    placeholder.value = "";
    placeholder.textContent = availableAgents.length ? "Select an agent account" : "No unassigned agents";
    agentSelect.append(placeholder);

    availableAgents.forEach((user) => {
        const option = document.createElement("option");
        option.value = String(user.id);
        option.textContent = `${user.name} (${user.email})`;
        agentSelect.append(option);
    });
    agentSelect.value = currentAgentId ? String(currentAgentId) : "";
}

function resetAgencyForm() {
    editingAgencyId = "";
    agencyForm.reset();
    document.getElementById("agencyFormTitle").textContent = "Add an agency";
    document.getElementById("agencySaveButton").textContent = "Add agency";
    document.getElementById("agencyCancelEdit").hidden = true;
    agencyFormError.hidden = true;
    renderAgencyAgentOptions("");
}

function editAgency(agency) {
    editingAgencyId = String(agency.id);
    document.getElementById("agencyName").value = agency.name;
    document.getElementById("agencyEmail").value = agency.email;
    document.getElementById("agencyPhone").value = agency.phone;
    document.getElementById("agencyLocation").value = agency.location;
    document.getElementById("agencyDescription").value = agency.description;
    document.getElementById("agencyRegistrationName").value = agency.registrationName || "";
    [...document.getElementById("agencyServiceTypes").options].forEach((option) => {
        option.selected = agency.serviceTypes.includes(option.value);
    });
    renderAgencyAgentOptions(agency.agentUserId);
    document.getElementById("agencyFormTitle").textContent = "Update agency";
    document.getElementById("agencySaveButton").textContent = "Save agency";
    document.getElementById("agencyCancelEdit").hidden = false;
    agencyForm.scrollIntoView({ behavior: "smooth", block: "start" });
}

function renderAgencies() {
    adminAgenciesList.replaceChildren();
    if (agencies.length === 0) {
        adminAgenciesList.append(createTextElement("p", "admin-muted", "No agencies have been added."));
        return;
    }

    agencies.forEach((agency) => {
        const card = document.createElement("article");
        card.className = "admin-service-card";
        const heading = document.createElement("div");
        heading.className = "admin-card-heading";
        heading.append(
            createTextElement("h3", "", agency.name),
            createTextElement("span", "admin-booking-type", "agency")
        );
        card.append(
            heading,
            createTextElement("p", "", agency.location),
            createTextElement("p", "", agency.email),
            createTextElement("p", "", agency.phone),
            createTextElement("p", "", agency.registrationName
                ? `Registered name: ${agency.registrationName}`
                : "Registered name: not provided"),
            createTextElement("p", "", `Service types: ${agency.serviceTypes.join(", ")}`),
            createTextElement("p", "", agency.agentName
                ? `Agent: ${agency.agentName} (${agency.agentEmail})`
                : "Agent: not assigned"),
            createTextElement("p", "", agency.description)
        );

        const actions = document.createElement("div");
        actions.className = "admin-form-actions";
        const editButton = document.createElement("button");
        editButton.type = "button";
        editButton.className = "admin-secondary-button";
        editButton.textContent = "Edit";
        editButton.addEventListener("click", () => editAgency(agency));

        const deleteButton = document.createElement("button");
        deleteButton.type = "button";
        deleteButton.className = "admin-danger-button";
        deleteButton.textContent = "Delete";
        deleteButton.addEventListener("click", async () => {
            if (!window.confirm(`Delete ${agency.name}? Its listings will be removed and its agent will become a USER.`)) {
                return;
            }
            deleteButton.disabled = true;
            try {
                await request(`/admin/agencies/${agency.id}`, { method: "DELETE" });
                await loadAgencies();
                await loadUsers();
            } catch (error) {
                showError(error instanceof Error ? error.message : "Could not delete the agency.");
                deleteButton.disabled = false;
            }
        });
        actions.append(editButton, deleteButton);
        card.append(actions);
        adminAgenciesList.append(card);
    });
}

async function loadAgencies() {
    const result = await request("/admin/agencies", { cache: "no-store" });
    if (!result || !Array.isArray(result.agencies)) {
        throw new Error("The agencies response is invalid.");
    }
    agencies = result.agencies;
    renderAgencies();
    renderAgencyAgentOptions();
}

function renderServiceRequests() {
    adminServiceRequestsList.replaceChildren();
    document.getElementById("adminServiceRequestsEmpty").hidden = serviceRequests.length > 0;
    serviceRequests.forEach((serviceRequest) => {
        const card = document.createElement("article");
        card.className = "admin-service-card";
        const heading = document.createElement("div");
        heading.className = "admin-card-heading";
        const statusLabel = serviceRequest.status === "APPROVED"
            ? "Confirmed"
            : serviceRequest.status[0] + serviceRequest.status.slice(1).toLowerCase();
        heading.append(
            createTextElement("h3", "", serviceRequest.companyName),
            createTextElement("span", "admin-booking-type", statusLabel)
        );
        card.append(
            heading,
            createTextElement("p", "", `Agent: ${serviceRequest.agentName} (${serviceRequest.agentEmail})`),
            createTextElement("p", "", `Registered name: ${serviceRequest.registrationName}`),
            createTextElement("p", "", `Contact: ${serviceRequest.phone}`),
            createTextElement("p", "", `Location: ${serviceRequest.location}`),
            createTextElement("p", "", `Requested services: ${serviceRequest.serviceTypes.join(", ")}`),
            createTextElement("p", "", serviceRequest.description || "No company description provided.")
        );

        if (serviceRequest.status === "PENDING") {
            const actions = document.createElement("div");
            actions.className = "admin-form-actions";
            ["approve", "cancel"].forEach((decision) => {
                const button = document.createElement("button");
                button.type = "button";
                button.className = decision === "approve" ? "admin-primary-button" : "admin-danger-button";
                button.textContent = decision === "approve" ? "Approve" : "Cancel";
                button.addEventListener("click", async () => {
                    button.disabled = true;
                    try {
                        await request(`/admin/agencies/service-requests/${serviceRequest.id}/${decision}`, {
                            method: "POST"
                        });
                        await Promise.all([loadServiceRequests(), loadAgencies(), loadUsers()]);
                        clearError();
                    } catch (error) {
                        showError(error instanceof Error ? error.message : "Could not review the service request.");
                        button.disabled = false;
                    }
                });
                actions.append(button);
            });
            card.append(actions);
        }
        adminServiceRequestsList.append(card);
    });
}

async function loadServiceRequests() {
    const result = await request("/admin/agencies/service-requests", { cache: "no-store" });
    if (!result || !Array.isArray(result.serviceRequests)) {
        throw new Error("The agent service requests response is invalid.");
    }
    serviceRequests = result.serviceRequests;
    renderServiceRequests();
}

serviceForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    serviceFormError.hidden = true;
    const requestBody = {
        category: document.getElementById("serviceCategory").value,
        name: document.getElementById("serviceName").value.trim(),
        country: document.getElementById("serviceCountry").value.trim(),
        location: document.getElementById("serviceLocation").value.trim(),
        rating: document.getElementById("serviceRating").value,
        price: document.getElementById("servicePrice").value.trim(),
        image: document.getElementById("serviceImage").value.trim(),
        description: document.getElementById("serviceDescription").value.trim(),
        facilities: document.getElementById("serviceFacilities").value
            .split("\n")
            .map((facility) => facility.trim())
            .filter(Boolean)
    };
    const saveButton = document.getElementById("serviceSaveButton");
    saveButton.disabled = true;
    try {
        await request(editingServiceId
            ? `/admin/services/${encodeURIComponent(editingServiceId)}`
            : "/admin/services", {
            method: editingServiceId ? "PUT" : "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(requestBody)
        });
        resetServiceForm();
        await loadServices();
        clearError();
    } catch (error) {
        serviceFormError.textContent = error instanceof Error ? error.message : "Could not save the service.";
        serviceFormError.hidden = false;
    } finally {
        saveButton.disabled = false;
    }
});

agencyForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    agencyFormError.hidden = true;
    const requestBody = {
        name: document.getElementById("agencyName").value.trim(),
        email: document.getElementById("agencyEmail").value.trim(),
        phone: document.getElementById("agencyPhone").value.trim(),
        location: document.getElementById("agencyLocation").value.trim(),
        description: document.getElementById("agencyDescription").value.trim(),
        registrationName: document.getElementById("agencyRegistrationName").value.trim(),
        serviceTypes: [...document.getElementById("agencyServiceTypes").selectedOptions]
            .map((option) => option.value),
        agentUserId: document.getElementById("agencyAgent").value
            ? Number(document.getElementById("agencyAgent").value)
            : null
    };
    const saveButton = document.getElementById("agencySaveButton");
    saveButton.disabled = true;
    try {
        await request(editingAgencyId
            ? `/admin/agencies/${encodeURIComponent(editingAgencyId)}`
            : "/admin/agencies", {
            method: editingAgencyId ? "PUT" : "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(requestBody)
        });
        resetAgencyForm();
        await loadAgencies();
        await loadUsers();
        clearError();
    } catch (error) {
        agencyFormError.textContent = error instanceof Error ? error.message : "Could not save the agency.";
        agencyFormError.hidden = false;
    } finally {
        saveButton.disabled = false;
    }
});

document.getElementById("serviceCancelEdit").addEventListener("click", resetServiceForm);
document.getElementById("agencyCancelEdit").addEventListener("click", resetAgencyForm);
document.querySelectorAll(".admin-tab").forEach((tab) => {
    tab.addEventListener("click", () => setActiveView(tab.dataset.view));
});
document.getElementById("adminCalendarPrevious").addEventListener("click", () => {
    visibleCalendarMonth = new Date(
        visibleCalendarMonth.getFullYear(),
        visibleCalendarMonth.getMonth() - 1,
        1
    );
    renderCalendar();
});
document.getElementById("adminCalendarNext").addEventListener("click", () => {
    visibleCalendarMonth = new Date(
        visibleCalendarMonth.getFullYear(),
        visibleCalendarMonth.getMonth() + 1,
        1
    );
    renderCalendar();
});
document.getElementById("adminSignout").addEventListener("click", async (event) => {
    const button = event.currentTarget;
    button.disabled = true;
    try {
        const response = await fetch(window.travelerApiUrl("/auth/signout"), {
            method: "POST",
            credentials: "include"
        });
        if (!response.ok) {
            throw new Error("Could not sign out.");
        }
        window.location.assign("../index.html");
    } catch (error) {
        showError(error instanceof Error ? error.message : "Could not sign out.");
        button.disabled = false;
    }
});

async function initializeAdminDashboard() {
    try {
        const session = await request("/auth/session", {});
        if (!session.authenticated) {
            window.location.replace("../signin/index.html?redirect=../admin/index.html");
            return;
        }
        if (session.role !== "ADMIN") {
            window.location.replace(session.role === "AGENT"
                ? "../agent/index.html"
                : "../booking/index.html");
            return;
        }

        adminUserName.textContent = `${session.name} · ADMIN`;
        adminAccessMessage.hidden = true;
        adminDashboard.hidden = false;
        await Promise.all([loadBookings(), loadServices(), loadAgencies(), loadUsers(), loadServiceRequests()]);
    } catch (error) {
        const message = error instanceof Error
            ? error.message
            : "Could not verify administrator access.";
        if (adminDashboard.hidden) {
            adminAccessMessage.textContent = message;
        } else {
            showError(message);
        }
    }
}

void initializeAdminDashboard();

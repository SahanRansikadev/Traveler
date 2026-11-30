const agentDashboard = document.getElementById("agentDashboard");
const agentAccessMessage = document.getElementById("agentAccessMessage");
const agentError = document.getElementById("agentError");
const agentBookingsList = document.getElementById("agentBookings");
const agentServicesList = document.getElementById("agentServices");
const agentServiceForm = document.getElementById("agentServiceForm");
const agentServiceFormError = document.getElementById("agentServiceFormError");
const agentProfileForm = document.getElementById("agentServiceRequestForm");
const agentProfileFormError = document.getElementById("agentProfileFormError");
const agentServiceRequestHistory = document.getElementById("agentServiceRequestHistory");

let agency = null;
let bookings = [];
let services = [];
let serviceRequests = [];
let agentName = "";
let agentEmail = "";
let editingServiceId = "";

function showAgentError(message) {
    agentError.textContent = message;
    agentError.hidden = false;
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

function createTextElement(tagName, className, text) {
    const element = document.createElement(tagName);
    element.className = className;
    element.textContent = text;
    return element;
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

function setActiveView(viewName) {
    document.querySelectorAll("[data-agent-view]").forEach((tab) => {
        tab.setAttribute("aria-selected", String(tab.dataset.agentView === viewName));
    });
    document.querySelectorAll(".agent-view").forEach((view) => {
        view.hidden = view.id !== `agent-view-${viewName}`;
    });
}

function updateStats() {
    document.getElementById("agentBookingCount").textContent = String(bookings.length);
    document.getElementById("agentPendingCount").textContent =
        String(bookings.filter((booking) => booking.status === "pending").length);
    document.getElementById("agentServiceCount").textContent = String(services.length);
}

function renderAgency() {
    const hasAgency = Boolean(agency);
    const hasPendingRequest = serviceRequests.some((serviceRequest) => serviceRequest.status === "PENDING");
    const serviceLabels = { hotel: "Hotel", transport: "Transport", travel: "Travel" };
    document.getElementById("agencyName").textContent = hasAgency ? agency.name : "Agent dashboard";
    document.title = `${hasAgency ? agency.name : "Agent"} | Agency dashboard`;
    document.getElementById("agencyMeta").textContent = hasAgency
        ? agency.location
        : "Submit your company details for approval to manage agency services.";
    document.getElementById("agencyEmail").textContent = hasAgency
        ? `Email: ${agency.email}`
        : "Your agency profile will appear here after approval.";
    document.getElementById("agencyPhone").textContent = hasAgency ? `Phone: ${agency.phone}` : "";
    document.getElementById("agencyLocation").textContent = hasAgency ? `Location: ${agency.location}` : "";
    document.getElementById("agencyRegistrationName").textContent = hasAgency
        ? `Registered name: ${agency.registrationName || "Not provided"}`
        : "";
    document.getElementById("agencyServiceTypes").textContent = hasAgency
        ? `Service types: ${agency.serviceTypes.map((type) => serviceLabels[type] || type).join(", ")}`
        : "";
    document.getElementById("agencyDescription").textContent = hasAgency ? agency.description : "";
    document.getElementById("agentApprovedProfile").hidden = !hasAgency;
    if (hasAgency) {
        document.getElementById("agentApprovedCompany").textContent = agency.name;
        document.getElementById("agentApprovedEmail").textContent = `Email: ${agency.email}`;
        document.getElementById("agentApprovedPhone").textContent = `Phone: ${agency.phone}`;
        document.getElementById("agentApprovedLocation").textContent = `Location: ${agency.location}`;
        document.getElementById("agentApprovedRegistration").textContent =
            `Registered name: ${agency.registrationName || "Not provided"}`;
        document.getElementById("agentApprovedServices").textContent =
            `Confirmed services: ${agency.serviceTypes.map((type) => serviceLabels[type] || type).join(", ")}`;
    }

    document.getElementById("agentRequestAgentName").value = agentName;
    document.getElementById("agentRequestEmail").value = agentEmail;
    document.getElementById("agentRequestCompany").value = hasAgency ? agency.name : "";
    document.getElementById("agentRequestRegistrationName").value =
        hasAgency ? agency.registrationName || "" : "";
    document.getElementById("agentRequestPhone").value = hasAgency ? agency.phone : "";
    document.getElementById("agentRequestLocation").value = hasAgency ? agency.location : "";
    document.getElementById("agentRequestDescription").value = hasAgency ? agency.description : "";
    document.getElementById("agentServiceRequestTitle").textContent = hasAgency
        ? "Add new service types"
        : "Request agency and service approval";
    document.getElementById("agentServiceRequestSubmit").textContent = hasAgency
        ? "Submit new services for approval"
        : "Submit for approval";
    agentProfileForm.hidden = hasAgency || hasPendingRequest;
    document.getElementById("agentAddServices").hidden = !hasAgency || hasPendingRequest;
    document.getElementById("agentServiceRequestCancel").hidden = !hasAgency;
    const requestMessage = document.getElementById("agentServiceRequestMessage");
    requestMessage.hidden = !hasPendingRequest;
    requestMessage.textContent = hasPendingRequest
        ? "Your service request is pending administrator approval."
        : "";

    const approvedTypes = new Set(agency ? agency.serviceTypes : []);
    const pendingTypes = new Set(serviceRequests
        .filter((serviceRequest) => serviceRequest.status === "PENDING")
        .flatMap((serviceRequest) => serviceRequest.serviceTypes));
    document.querySelectorAll("#agentRequestServiceTypes input[type=checkbox]").forEach((input) => {
        input.checked = false;
        input.disabled = approvedTypes.has(input.value) || pendingTypes.has(input.value);
    });

    document.querySelectorAll("[data-agent-view]").forEach((tab) => {
        const restrictedView = tab.dataset.agentView === "bookings" || tab.dataset.agentView === "services";
        tab.hidden = restrictedView && !hasAgency;
    });
    const categorySelect = document.getElementById("agentServiceCategory");
    categorySelect.replaceChildren();
    (agency ? agency.serviceTypes : []).forEach((type) => {
        const option = document.createElement("option");
        option.value = type;
        option.textContent = serviceLabels[type] || type;
        categorySelect.append(option);
    });
    renderServiceRequestHistory();
}

function renderServiceRequestHistory() {
    agentServiceRequestHistory.replaceChildren();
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
            createTextElement("p", "", `Requested services: ${serviceRequest.serviceTypes.join(", ")}`),
            createTextElement("p", "", `Registered name: ${serviceRequest.registrationName}`),
            createTextElement("p", "", `Location: ${serviceRequest.location}`)
        );
        agentServiceRequestHistory.append(card);
    });
}

function renderBookings() {
    agentBookingsList.replaceChildren();
    document.getElementById("agentBookingsEmpty").hidden = bookings.length > 0;
    bookings.forEach((booking) => {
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
            ["Customer", `${booking.userName} (${booking.userEmail})`],
            ["Guest", `${booking.name} (${booking.email})`],
            ["Phone", booking.phone],
            ["Quantity", String(booking.quantity)],
            ["Reference", booking.reference]
        ].forEach(([label, value]) => {
            const row = document.createElement("p");
            row.append(document.createTextNode(`${label}: `));
            row.append(createTextElement("strong", "", value));
            meta.append(row);
        });

        const controls = document.createElement("form");
        controls.className = "admin-booking-controls";
        const dateLabel = document.createElement("label");
        dateLabel.textContent = "Booking date";
        const dateInput = document.createElement("input");
        dateInput.type = "date";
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
        controls.append(dateLabel, statusLabel, saveButton);
        controls.addEventListener("submit", async (event) => {
            event.preventDefault();
            saveButton.disabled = true;
            try {
                await request(`/agent/bookings/${encodeURIComponent(booking.reference)}`, {
                    method: "PATCH",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify({ date: dateInput.value, status: statusSelect.value })
                });
                await loadDashboard();
            } catch (error) {
                showAgentError(error instanceof Error ? error.message : "Could not update the booking.");
                saveButton.disabled = false;
            }
        });

        card.append(heading, meta, controls);
        agentBookingsList.append(card);
    });
}

function resetServiceForm() {
    editingServiceId = "";
    agentServiceForm.reset();
    document.getElementById("agentServiceCountry").value = "Sri Lanka";
    document.getElementById("agentServiceRating").value = "5";
    document.getElementById("agentServiceFormTitle").textContent = "Add a listing";
    document.getElementById("agentServiceSave").textContent = "Add listing";
    document.getElementById("agentServiceCancel").hidden = true;
    agentServiceFormError.hidden = true;
}

function editService(service) {
    editingServiceId = service.id;
    document.getElementById("agentServiceCategory").value = service.category;
    document.getElementById("agentServiceName").value = service.name;
    document.getElementById("agentServiceCountry").value = service.country;
    document.getElementById("agentServiceLocation").value = service.location;
    document.getElementById("agentServiceRating").value = service.rating;
    document.getElementById("agentServicePrice").value = service.price;
    document.getElementById("agentServiceImage").value = service.image;
    document.getElementById("agentServiceDescription").value = service.description;
    document.getElementById("agentServiceFacilities").value = service.facilities.join("\n");
    document.getElementById("agentServiceFormTitle").textContent = "Update listing";
    document.getElementById("agentServiceSave").textContent = "Save listing";
    document.getElementById("agentServiceCancel").hidden = false;
    agentServiceForm.scrollIntoView({ behavior: "smooth", block: "start" });
}

function renderServices() {
    agentServicesList.replaceChildren();
    if (services.length === 0) {
        agentServicesList.append(createTextElement("p", "admin-muted", "Your agency has no listings yet."));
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
                await request(`/agent/services/${encodeURIComponent(service.id)}`, { method: "DELETE" });
                await loadDashboard();
            } catch (error) {
                showAgentError(error instanceof Error ? error.message : "Could not delete the listing.");
                deleteButton.disabled = false;
            }
        });
        actions.append(editButton, deleteButton);
        card.append(actions);
        agentServicesList.append(card);
    });
}

async function loadDashboard() {
    const result = await request("/agent", { cache: "no-store" });
    if (!result || (result.agency && !Array.isArray(result.agency.serviceTypes))
        || !Array.isArray(result.bookings) || !Array.isArray(result.services)
        || !Array.isArray(result.serviceRequests)) {
        throw new Error("The agency dashboard response is invalid.");
    }
    agentName = result.agentName;
    agentEmail = result.agentEmail;
    agency = result.agency;
    bookings = result.bookings;
    serviceRequests = result.serviceRequests;
    services = agency ? result.services.filter((service) => agency.serviceTypes.includes(service.category)) : [];
    agentError.hidden = true;
    renderAgency();
    renderBookings();
    renderServices();
    updateStats();
}

agentServiceForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    agentServiceFormError.hidden = true;
    const requestBody = {
        category: document.getElementById("agentServiceCategory").value,
        name: document.getElementById("agentServiceName").value.trim(),
        country: document.getElementById("agentServiceCountry").value.trim(),
        location: document.getElementById("agentServiceLocation").value.trim(),
        rating: document.getElementById("agentServiceRating").value,
        price: document.getElementById("agentServicePrice").value.trim(),
        image: document.getElementById("agentServiceImage").value.trim(),
        description: document.getElementById("agentServiceDescription").value.trim(),
        facilities: document.getElementById("agentServiceFacilities").value
            .split("\n")
            .map((facility) => facility.trim())
            .filter(Boolean)
    };
    const saveButton = document.getElementById("agentServiceSave");
    saveButton.disabled = true;
    try {
        await request(editingServiceId
            ? `/agent/services/${encodeURIComponent(editingServiceId)}`
            : "/agent/services", {
            method: editingServiceId ? "PUT" : "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(requestBody)
        });
        resetServiceForm();
        await loadDashboard();
    } catch (error) {
        agentServiceFormError.textContent = error instanceof Error ? error.message : "Could not save the listing.";
        agentServiceFormError.hidden = false;
    } finally {
        saveButton.disabled = false;
    }
});

agentProfileForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    agentProfileFormError.hidden = true;
    const selectedServiceTypes = [...document.querySelectorAll("#agentRequestServiceTypes input:checked")]
        .map((input) => input.value);
    if (selectedServiceTypes.length === 0 || selectedServiceTypes.length > 3) {
        agentProfileFormError.textContent = "Select between one and three service types.";
        agentProfileFormError.hidden = false;
        return;
    }
    const saveButton = document.getElementById("agentServiceRequestSubmit");
    saveButton.disabled = true;
    try {
        await request("/agent/service-requests", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({
                companyName: document.getElementById("agentRequestCompany").value.trim(),
                registrationName: document.getElementById("agentRequestRegistrationName").value.trim(),
                phone: document.getElementById("agentRequestPhone").value.trim(),
                location: document.getElementById("agentRequestLocation").value.trim(),
                description: document.getElementById("agentRequestDescription").value.trim(),
                serviceTypes: selectedServiceTypes
            })
        });
        await loadDashboard();
        setActiveView("profile");
    } catch (error) {
        agentProfileFormError.textContent = error instanceof Error ? error.message : "Could not save your profile.";
        agentProfileFormError.hidden = false;
    } finally {
        saveButton.disabled = false;
    }
});

document.getElementById("agentServiceCancel").addEventListener("click", resetServiceForm);
document.getElementById("agentAddServices").addEventListener("click", () => {
    agentProfileForm.hidden = false;
    agentProfileForm.scrollIntoView({ behavior: "smooth", block: "start" });
});
document.getElementById("agentServiceRequestCancel").addEventListener("click", () => {
    agentProfileForm.hidden = true;
    agentProfileFormError.hidden = true;
});
document.querySelectorAll("[data-agent-view]").forEach((tab) => {
    tab.addEventListener("click", () => setActiveView(tab.dataset.agentView));
});
document.getElementById("agentSignout").addEventListener("click", async (event) => {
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
        showAgentError(error instanceof Error ? error.message : "Could not sign out.");
        button.disabled = false;
    }
});

async function initializeAgentDashboard() {
    try {
        const session = await request("/auth/session", {});
        if (!session.authenticated) {
            window.location.replace("../signin/index.html");
            return;
        }
        if (session.role !== "AGENT") {
            const destination = session.role === "ADMIN"
                ? "../admin/index.html"
                : "../booking/index.html";
            window.location.replace(destination);
            return;
        }

        document.getElementById("agentUserName").textContent = `${session.name} · AGENT`;
        await loadDashboard();
        agentAccessMessage.hidden = true;
        agentDashboard.hidden = false;
    } catch (error) {
        agentAccessMessage.textContent = error instanceof Error
            ? error.message
            : "Could not load your agency dashboard.";
    }
}

void initializeAgentDashboard();

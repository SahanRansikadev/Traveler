const configuredAuthUrl = window.TRAVELER_API_BASE_URL || "";
window.TRAVELER_API_ROOT = window.TRAVELER_API_ROOT
    || (configuredAuthUrl
        ? configuredAuthUrl.replace(/\/auth\/?$/, "")
        : `${window.location.protocol}//${window.location.hostname || "localhost"}:8080/api`);
window.TRAVELER_API_ROOT = window.TRAVELER_API_ROOT.replace(/\/+$/, "");
window.travelerApiUrl = (path) => `${window.TRAVELER_API_ROOT}${path}`;

window.loadTravelerCatalog = async () => {
    const response = await fetch(window.travelerApiUrl("/services"), {
        credentials: "include",
        cache: "no-store"
    });
    if (!response.ok) {
        throw new Error("Could not load the service catalog.");
    }

    const result = await response.json();
    if (!result || !Array.isArray(result.services)) {
        throw new Error("The service catalog response is invalid.");
    }

    const catalog = { hotel: [], transport: [], travel: [] };
    result.services.forEach((service) => {
        if (!service || !Object.prototype.hasOwnProperty.call(catalog, service.category)
            || typeof service.id !== "string"
            || typeof service.name !== "string"
            || typeof service.country !== "string"
            || typeof service.location !== "string"
            || typeof service.rating !== "string"
            || typeof service.price !== "string"
            || typeof service.image !== "string"
            || typeof service.description !== "string"
            || !Array.isArray(service.facilities)) {
            throw new Error("The service catalog contains an invalid entry.");
        }
        catalog[service.category].push(service);
    });

    return catalog;
};

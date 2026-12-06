(() => {
    const root = document.documentElement;
    const storageKey = "traveler-theme";
    const imageDirectoryUrl = new URL("../images/", document.currentScript.src);
    let theme = "light";

    try {
        const savedTheme = window.localStorage.getItem(storageKey);
        if (savedTheme === "light" || savedTheme === "dark") {
            theme = savedTheme;
        }
    } catch (error) {
        console.error("Could not read the saved theme preference.", error);
    }

    root.dataset.theme = theme;

    function updateBrowserThemeColor() {
        const themeColor = document.querySelector('meta[name="theme-color"]');
        if (themeColor) {
            themeColor.content = root.dataset.theme === "dark" ? "#10191f" : "#f5fbfd";
        }
    }

    let updateSwitcherState = () => {};

    window.addEventListener("storage", (event) => {
        if (event.key !== storageKey && event.key !== null) {
            return;
        }

        theme = event.newValue === "dark" ? "dark" : "light";
        root.dataset.theme = theme;
        updateBrowserThemeColor();
        updateSwitcherState();
    });

    function initializeThemeSwitcher() {
        root.classList.add("theme-ready");
        if (root.classList.contains("auth-embedded")) {
            return;
        }

        if (document.querySelector(".theme-switcher")) {
            return;
        }

        const switcher = document.createElement("div");
        switcher.className = "theme-switcher";
        switcher.innerHTML = `
            <button class="theme-pull-switch" type="button" aria-pressed="false">
                <img class="theme-bulb-image" alt="" aria-hidden="true">
                <img class="theme-rope-image" alt="" aria-hidden="true">
                <span class="theme-switch-sr-only" aria-live="polite"></span>
            </button>
        `;

        const button = switcher.querySelector(".theme-pull-switch");
        button.querySelector(".theme-rope-image").src = new URL("Switch-Rope.png", imageDirectoryUrl).href;
        const announcement = switcher.querySelector(".theme-switch-sr-only");
        let pointerStartY = null;
        let pullDistance = 0;
        let ignoreNextClick = false;

        updateSwitcherState = function () {
            const isDark = root.dataset.theme === "dark";
            const nextMode = isDark ? "light" : "dark";
            const label = `Pull cord to switch to ${nextMode} mode`;

            button.querySelector(".theme-bulb-image").src = new URL(
                isDark ? "Light-ON.png" : "Light-OFF.png",
                imageDirectoryUrl
            ).href;
            button.setAttribute("aria-label", label);
            button.setAttribute("aria-pressed", String(isDark));
            button.title = label;
            announcement.textContent = isDark ? "Dark mode on" : "Light mode on";
        };

        function triggerPullAnimation() {
            button.classList.remove("is-pulling");
            void button.offsetWidth;
            button.classList.add("is-pulling");
        }

        function toggleTheme() {
            const nextTheme = root.dataset.theme === "dark" ? "light" : "dark";
            root.dataset.theme = nextTheme;

            try {
                window.localStorage.setItem(storageKey, nextTheme);
            } catch (error) {
                console.error("Could not save the theme preference.", error);
            }

            updateBrowserThemeColor();
            updateSwitcherState();
            triggerPullAnimation();
        }

        button.addEventListener("click", (event) => {
            if (ignoreNextClick) {
                event.preventDefault();
                return;
            }
            toggleTheme();
        });

        button.addEventListener("pointerdown", (event) => {
            if (event.button !== 0) {
                return;
            }

            pointerStartY = event.clientY;
            pullDistance = 0;
            button.classList.add("is-dragging");
            button.setPointerCapture(event.pointerId);
        });

        button.addEventListener("pointermove", (event) => {
            if (pointerStartY === null) {
                return;
            }

            pullDistance = Math.max(pullDistance, Math.max(0, event.clientY - pointerStartY));
            const offset = Math.min(pullDistance, 30);
            button.style.setProperty("--pull-offset", `${offset}px`);
        });

        function finishPull(cancelled) {
            if (pointerStartY === null) {
                return;
            }

            const didPull = !cancelled && pullDistance >= 14;
            pointerStartY = null;
            pullDistance = 0;
            button.classList.remove("is-dragging");
            button.style.removeProperty("--pull-offset");

            if (didPull) {
                ignoreNextClick = true;
                toggleTheme();
                window.setTimeout(() => {
                    ignoreNextClick = false;
                }, 0);
            }
        }

        button.addEventListener("pointerup", () => finishPull(false));
        button.addEventListener("pointercancel", () => finishPull(true));

        updateBrowserThemeColor();
        updateSwitcherState();
        document.body.append(switcher);
    }

    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", initializeThemeSwitcher, { once: true });
    } else {
        initializeThemeSwitcher();
    }
})();

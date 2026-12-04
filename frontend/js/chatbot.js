const chatbotScriptUrl = document.currentScript.src;
const chatbotStylesheet = document.createElement("link");
chatbotStylesheet.rel = "stylesheet";
chatbotStylesheet.href = new URL("../css/chatbot.css", chatbotScriptUrl).href;
document.head.append(chatbotStylesheet);

const chatbotApiBaseUrl = window.TRAVELER_CHAT_API_BASE_URL ||
    `${window.location.protocol}//${window.location.hostname || "localhost"}:8080`;
const chatbotApiUrl = new URL("/api/chat", chatbotApiBaseUrl).toString();
const maxConversationMessages = 12;
const conversation = [];

const chatbot = document.createElement("section");
chatbot.className = "traveler-chat";
chatbot.innerHTML = `
    <button class="traveler-chat-launcher" type="button" aria-expanded="false" aria-controls="traveler-chat-panel">
        <span class="traveler-chat-launcher-icon" aria-hidden="true"></span>
        <span>Ask Traveler</span>
    </button>
    <div class="traveler-chat-panel" id="traveler-chat-panel" role="dialog" aria-label="Traveler AI travel assistant" hidden>
        <header class="traveler-chat-header">
            <div>
                <p class="traveler-chat-title">Traveler Assistant</p>
                <p class="traveler-chat-subtitle">Ask me about travelling in Sri Lanka</p>
            </div>
            <button class="traveler-chat-close" type="button" aria-label="Close chat">&times;</button>
        </header>
        <div class="traveler-chat-messages" role="log" aria-live="polite" aria-relevant="additions">
            <p class="traveler-chat-message traveler-chat-message-assistant">Ayubowan! I can help you plan your Sri Lanka trip. What would you like to know?</p>
        </div>
        <form class="traveler-chat-form">
            <label class="traveler-chat-input-label" for="traveler-chat-input">Your message</label>
            <input id="traveler-chat-input" name="message" type="text" maxlength="1000" placeholder="Ask about your trip..." autocomplete="off" required>
            <button class="traveler-chat-send" type="submit" aria-label="Send message">Send</button>
        </form>
        <p class="traveler-chat-disclaimer">Travel suggestions only. Check availability and details before booking.</p>
    </div>
`;
document.body.append(chatbot);

const launcher = chatbot.querySelector(".traveler-chat-launcher");
const closeButton = chatbot.querySelector(".traveler-chat-close");
const panel = chatbot.querySelector(".traveler-chat-panel");
const messageList = chatbot.querySelector(".traveler-chat-messages");
const chatForm = chatbot.querySelector(".traveler-chat-form");
const messageInput = chatbot.querySelector("#traveler-chat-input");
const sendButton = chatbot.querySelector(".traveler-chat-send");

function setChatOpen(isOpen) {
    panel.hidden = !isOpen;
    launcher.setAttribute("aria-expanded", String(isOpen));
    if (isOpen) {
        messageInput.focus();
    } else {
        launcher.focus();
    }
}

function appendMessage(text, role) {
    const message = document.createElement("p");
    message.className = `traveler-chat-message traveler-chat-message-${role}`;
    message.textContent = text;
    messageList.append(message);
    messageList.scrollTop = messageList.scrollHeight;
}

launcher.addEventListener("click", () => setChatOpen(panel.hidden));
closeButton.addEventListener("click", () => setChatOpen(false));

document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && !panel.hidden) {
        setChatOpen(false);
    }
});

chatForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const text = messageInput.value.trim();
    if (!text || sendButton.disabled) {
        return;
    }

    const previousConversation = conversation.slice();
    if (conversation.length + 2 > maxConversationMessages) {
        conversation.splice(0, 2);
    }
    conversation.push({ role: "user", text });
    appendMessage(text, "user");
    messageInput.value = "";
    messageInput.disabled = true;
    sendButton.disabled = true;

    const thinkingMessage = document.createElement("p");
    thinkingMessage.className = "traveler-chat-message traveler-chat-message-assistant traveler-chat-thinking";
    thinkingMessage.textContent = "Thinking...";
    messageList.append(thinkingMessage);
    messageList.scrollTop = messageList.scrollHeight;

    try {
        const response = await fetch(chatbotApiUrl, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ messages: conversation })
        });
        let result;
        try {
            result = await response.json();
        } catch {
            throw new Error("Could not read the travel assistant response. Check the backend URL and try again.");
        }
        thinkingMessage.remove();

        if (!response.ok) {
            throw new Error(result.message || "The travel assistant is unavailable. Please try again.");
        }
        if (typeof result.reply !== "string" || !result.reply.trim()) {
            throw new Error("The travel assistant returned an empty reply. Please try again.");
        }

        conversation.push({ role: "model", text: result.reply });
        appendMessage(result.reply, "assistant");
    } catch (error) {
        conversation.splice(0, conversation.length, ...previousConversation);
        thinkingMessage.remove();
        appendMessage(error.message || "Could not connect to the travel assistant. Please try again.", "assistant");
    } finally {
        messageInput.disabled = false;
        sendButton.disabled = false;
        messageInput.focus();
    }
});

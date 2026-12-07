export const el = (tag, text = "", className = "") => {
  const item = document.createElement(tag);
  if (text !== "") item.textContent = String(text);
  if (className) item.className = className;
  return item;
};

export const byId = id => document.getElementById(id);

export function notify(message = "", error = false) {
  const appMessage = byId("app-message");
  appMessage.textContent = message;
  appMessage.style.color = error ? "#a13e47" : "";
}

const STORAGE_KEY = "voltix_service_folders_v1";

const DEFAULT_SERVICE_ITEMS = [
  { id: "vaj", name: "Vaj", defaultUnit: "5 litra" },
  { id: "filter_ajri", name: "Filteri i ajrit", defaultUnit: "1 copë" },
  { id: "filter_kabine", name: "Filteri i kabinës", defaultUnit: "1 copë" },
  { id: "filter_vaji", name: "Filteri i vajit", defaultUnit: "1 copë" },
  { id: "filter_nafte", name: "Filteri i naftës", defaultUnit: "1 copë" }
];

let folders = loadFolders();
let activeFolderId = null;
let tempExtraItems = [];

// DOM Elements
const homeView = document.getElementById("homeView");
const detailView = document.getElementById("detailView");
const searchInput = document.getElementById("searchInput");
const emptyState = document.getElementById("emptyState");
const foldersList = document.getElementById("foldersList");

const folderModal = document.getElementById("folderModal");
const createFolderForm = document.getElementById("createFolderForm");

const serviceModal = document.getElementById("serviceModal");
const serviceForm = document.getElementById("serviceForm");
const standardItemsGrid = document.getElementById("standardItemsGrid");
const checkedCounterBadge = document.getElementById("checkedCounterBadge");
const extraTagsContainer = document.getElementById("extraTagsContainer");

// Initialize Watermark
function initWatermark() {
  const bg = document.getElementById("watermarkBg");
  bg.innerHTML = Array(90).fill("<span>VOLTIX</span>").join("");
}

function getTodayISO() {
  return new Date().toISOString().split("T")[0];
}

function getCurrentTimeHHMM() {
  const now = new Date();
  return now.toTimeString().slice(0, 5);
}

function loadFolders() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    return raw ? JSON.parse(raw) : [];
  } catch {
    return [];
  }
}

function saveFolders() {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(folders));
}

// Theme Toggle
document.getElementById("themeToggleBtn").addEventListener("click", (e) => {
  document.body.classList.toggle("light-mode");
  const isLight = document.body.classList.contains("light-mode");
  e.target.textContent = isLight ? "🌙 Dark" : "☀️ Light";
});

// Export & Import JSON
document.getElementById("exportJsonBtn").addEventListener("click", () => {
  const blob = new Blob([JSON.stringify(folders, null, 2)], { type: "application/json" });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = `voltix-servis-${getTodayISO()}.json`;
  a.click();
  URL.revokeObjectURL(url);
});

const importFileInput = document.getElementById("importFileInput");
document.getElementById("importJsonBtn").addEventListener("click", () => importFileInput.click());

importFileInput.addEventListener("change", (e) => {
  const file = e.target.files[0];
  if (!file) return;
  const reader = new FileReader();
  reader.onload = (event) => {
    try {
      const imported = JSON.parse(event.target.result);
      if (Array.isArray(imported)) {
        folders = imported;
        saveFolders();
        renderFolders();
        alert("Të dhënat u importuan me sukses!");
      } else {
        alert("Skedari JSON nuk është i vlefshëm.");
      }
    } catch {
      alert("Gabim gjatë leximit të JSON.");
    }
  };
  reader.readAsText(file);
  importFileInput.value = "";
});

// Render Home Folder List
function renderFolders() {
  const query = searchInput.value.trim().toLowerCase();

  const filtered = folders.filter((folder) => {
    const basicMatch =
      folder.name.toLowerCase().includes(query) ||
      folder.car.toLowerCase().includes(query) ||
      (folder.serial || "").toLowerCase().includes(query) ||
      folder.date.includes(query);

    const visitsMatch = folder.visits.some(
      (v) =>
        v.date.includes(query) ||
        (v.km || "").toLowerCase().includes(query) ||
        (v.servisItems.length > 0 && "servis".includes(query)) ||
        v.servisItems.some((s) => s.name.toLowerCase().includes(query)) ||
        v.extraItems.some((ex) => ex.name.toLowerCase().includes(query))
    );

    return basicMatch || visitsMatch;
  });

  if (folders.length === 0) {
    emptyState.classList.remove("hidden");
    foldersList.innerHTML = "";
    return;
  }

  emptyState.classList.add("hidden");

  if (filtered.length === 0) {
    foldersList.innerHTML = `<p class="muted-text">Nuk u gjet asnjë rezultat për "${searchInput.value}".</p>`;
    return;
  }

  foldersList.innerHTML = filtered
    .map(
      (folder) => `
      <div class="folder-card" onclick="openFolder('${folder.id}')">
        <div class="folder-card-top">
          <h3>${escapeHTML(folder.name)}</h3>
          <span class="pill-badge">${folder.visits.length} vizita</span>
        </div>
        <div class="folder-meta">
          ${escapeHTML(folder.date)} • ${escapeHTML(folder.car)} ${folder.serial ? "• Seria: " + escapeHTML(folder.serial) : ""}
        </div>
        <div class="folder-card-footer">
          <span class="muted-text">Hap follderin →</span>
          <button class="delete-link" onclick="deleteFolder(event, '${folder.id}')">Fshi</button>
        </div>
      </div>
    `
    )
    .join("");
}

searchInput.addEventListener("input", renderFolders);

// Create Folder Modal Handlers
document.getElementById("openCreateFolderBtn").addEventListener("click", () => {
  document.getElementById("clientDateInput").value = getTodayISO();
  folderModal.classList.remove("hidden");
});

function closeFolderModal() {
  folderModal.classList.add("hidden");
  createFolderForm.reset();
}

document.getElementById("closeFolderModalBtn").addEventListener("click", closeFolderModal);
document.getElementById("cancelFolderBtn").addEventListener("click", closeFolderModal);

createFolderForm.addEventListener("submit", (e) => {
  e.preventDefault();
  const newFolder = {
    id: Date.now().toString(),
    name: document.getElementById("clientNameInput").value.trim(),
    car: document.getElementById("clientCarInput").value.trim(),
    serial: document.getElementById("clientSerialInput").value.trim(),
    date: document.getElementById("clientDateInput").value,
    visits: []
  };
  folders.unshift(newFolder);
  saveFolders();
  closeFolderModal();
  renderFolders();
  openFolder(newFolder.id);
});

window.deleteFolder = function (event, folderId) {
  event.stopPropagation();
  if (!confirm("A jeni i sigurt që doni të fshini këtë follder?")) return;
  folders = folders.filter((f) => f.id !== folderId);
  saveFolders();
  renderFolders();
};

// Open Folder Detail View
window.openFolder = function (folderId) {
  activeFolderId = folderId;
  const folder = folders.find((f) => f.id === folderId);
  if (!folder) return;

  homeView.classList.add("hidden");
  detailView.classList.remove("hidden");

  document.getElementById("detailClientName").textContent = folder.name;
  document.getElementById("detailClientMeta").textContent = `${folder.date} • ${folder.car}${
    folder.serial ? " • Seria: " + folder.serial : ""
  }`;

  renderVisits(folder);
};

document.getElementById("backToFoldersBtn").addEventListener("click", () => {
  activeFolderId = null;
  detailView.classList.add("hidden");
  homeView.classList.remove("hidden");
  renderFolders();
});

function renderVisits(folder) {
  const count = folder.visits.length;
  document.getElementById("visitCountBadge").textContent = `${count} ${count === 1 ? "vizitë" : "vizita"}`;

  const container = document.getElementById("visitsContainer");
  if (count === 0) {
    container.innerHTML = `<p class="muted-text">Ende nuk ka vizita të regjistruara për këtë person.</p>`;
    return;
  }

  container.innerHTML = folder.visits
    .map((visit, idx) => {
      const visitNumber = idx + 1;
      const servisBlock =
        visit.servisItems.length > 0
          ? `
          <div class="servis-summary-box">
            <div class="servis-summary-top">
              <span>✓ SERVIS</span>
              <span>${visit.servisItems.length} pika të kryera</span>
            </div>
            <div class="chips-wrap">
              ${visit.servisItems
                .map(
                  (item) =>
                    `<span class="chip-green">✓ <strong>${escapeHTML(item.name)}</strong> (${escapeHTML(item.unit)} • ${escapeHTML(item.date)})</span>`
                )
                .join("")}
            </div>
          </div>
        `
          : "";

      const extraBlock =
        visit.extraItems.length > 0
          ? `
          <div class="chips-wrap">
            ${visit.extraItems
              .map(
                (ex) =>
                  `<span class="chip-amber">+ <strong>${escapeHTML(ex.name)},</strong> (${escapeHTML(ex.unit)} • ${escapeHTML(ex.date)})</span>`
              )
              .join("")}
          </div>
        `
          : "";

      return `
        <div class="visit-card">
          <div class="visit-card-header">
            <div class="visit-title-group">
              <span class="visit-badge">Vizita #${visitNumber}</span>
              <span class="visit-date-text">${escapeHTML(visit.date)} • ${escapeHTML(visit.time)}</span>
              ${visit.km ? `<span class="visit-km-text">• ${escapeHTML(visit.km)}</span>` : ""}
            </div>
            <button class="delete-link" onclick="deleteVisit('${visit.id}')">Fshi</button>
          </div>
          ${servisBlock}
          ${extraBlock}
        </div>
      `;
    })
    .join("");
}

window.deleteVisit = function (visitId) {
  const folder = folders.find((f) => f.id === activeFolderId);
  if (!folder) return;
  folder.visits = folder.visits.filter((v) => v.id !== visitId);
  saveFolders();
  renderVisits(folder);
};

// Service Registration Modal
document.getElementById("openServiceModalBtn").addEventListener("click", () => {
  const today = getTodayISO();
  document.getElementById("visitDateInput").value = today;
  document.getElementById("visitKmInput").value = "";
  document.getElementById("extraDateInput").value = today;
  tempExtraItems = [];
  renderExtraTags();

  standardItemsGrid.innerHTML = DEFAULT_SERVICE_ITEMS.map(
    (item) => `
    <div class="service-item-box">
      <label class="service-item-check">
        <input type="checkbox" class="srv-checkbox" data-id="${item.id}" checked />
        <span>${item.name}</span>
      </label>
      <div class="service-item-inputs">
        <label class="mini-field">
          <span>Njësia</span>
          <input type="text" class="input-field srv-unit" data-id="${item.id}" value="${item.defaultUnit}" />
        </label>
        <label class="mini-field">
          <span>Data</span>
          <input type="date" class="input-field srv-date" data-id="${item.id}" value="${today}" />
        </label>
      </div>
    </div>
  `
  ).join("");

  updateCheckedCounter();
  document.querySelectorAll(".srv-checkbox").forEach((cb) => {
    cb.addEventListener("change", updateCheckedCounter);
  });

  serviceModal.classList.remove("hidden");
});

// Sync top visit date to item dates when changed
document.getElementById("visitDateInput").addEventListener("change", (e) => {
  const newDate = e.target.value;
  document.querySelectorAll(".srv-date").forEach((inp) => (inp.value = newDate));
  document.getElementById("extraDateInput").value = newDate;
});

function updateCheckedCounter() {
  const checkedCount = document.querySelectorAll(".srv-checkbox:checked").length;
  checkedCounterBadge.textContent = `✓ ${checkedCount}/5`;
}

// Extra Items Logic
document.getElementById("addExtraItemBtn").addEventListener("click", () => {
  const nameInp = document.getElementById("extraNameInput");
  const unitInp = document.getElementById("extraUnitInput");
  const dateInp = document.getElementById("extraDateInput");

  const name = nameInp.value.trim();
  if (!name) return;

  tempExtraItems.push({
    name,
    unit: unitInp.value.trim() || "copë",
    date: dateInp.value || getTodayISO()
  });

  nameInp.value = "";
  renderExtraTags();
});

function renderExtraTags() {
  extraTagsContainer.innerHTML = tempExtraItems
    .map(
      (item, index) => `
      <span class="chip-amber">
        + <strong>${escapeHTML(item.name)},</strong> (${escapeHTML(item.unit)} • ${escapeHTML(item.date)})
        <span class="chip-remove" onclick="removeExtraTag(${index})">✕</span>
      </span>
    `
    )
    .join("");
}

window.removeExtraTag = function (index) {
  tempExtraItems.splice(index, 1);
  renderExtraTags();
};

document.getElementById("cancelServiceBtn").addEventListener("click", () => {
  serviceModal.classList.add("hidden");
});

serviceForm.addEventListener("submit", (e) => {
  e.preventDefault();
  const folder = folders.find((f) => f.id === activeFolderId);
  if (!folder) return;

  const servisItems = [];
  DEFAULT_SERVICE_ITEMS.forEach((item) => {
    const checkbox = document.querySelector(`.srv-checkbox[data-id="${item.id}"]`);
    if (checkbox && checkbox.checked) {
      const unit = document.querySelector(`.srv-unit[data-id="${item.id}"]`).value.trim();
      const date = document.querySelector(`.srv-date[data-id="${item.id}"]`).value;
      servisItems.push({ name: item.name, unit, date });
    }
  });

  if (servisItems.length === 0 && tempExtraItems.length === 0) {
    alert("Zgjidhni të paktën një pikë servisi ose shtoni një send ekstra.");
    return;
  }

  const newVisit = {
    id: Date.now().toString(),
    date: document.getElementById("visitDateInput").value,
    time: getCurrentTimeHHMM(),
    km: document.getElementById("visitKmInput").value.trim(),
    servisItems,
    extraItems: [...tempExtraItems]
  };

  folder.visits.push(newVisit);
  saveFolders();
  serviceModal.classList.add("hidden");
  renderVisits(folder);
});

function escapeHTML(str) {
  return String(str)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;");
}

// Start App
initWatermark();
renderFolders();

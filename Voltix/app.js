const API_URL = "api.php";

const DEFAULT_SERVICE_ITEMS = [
  { id: "vaji", name: "Vaji", placeholder: "p.sh. 0W005" },
  { id: "filter_vajit", name: "Filteri i vajit", placeholder: "" },
  { id: "filter_ajrit", name: "Filteri i ajrit", placeholder: "" },
  { id: "filter_naftes", name: "Filteri i naftes", placeholder: "" },
  { id: "filter_benzines", name: "Filteri i benzines", placeholder: "" },
  { id: "filter_kabines", name: "Filteri i kabines", placeholder: "" }
];

let folders = [];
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

function initWatermark() {
  const bg = document.getElementById("watermarkBg");
  bg.innerHTML = Array(90).fill("<span>VOLTIX</span>").join("");
}

function getTodayISO() {
  return new Date().toISOString().split("T")[0];
}

function getCurrentTimeHHMM() {
  return new Date().toTimeString().slice(0, 5);
}

// Fetch all data from MySQL via PHP
async function fetchFoldersFromDB() {
  try {
    const res = await fetch(`${API_URL}?action=get_all`);
    const data = await res.json();
    if (Array.isArray(data)) {
      folders = data;
      renderFolders();
      if (activeFolderId) {
        const current = folders.find((f) => f.id === activeFolderId);
        if (current) renderVisits(current);
      }
    }
  } catch (err) {
    console.error("Gabim gjatë ngarkimit nga databaza:", err);
  }
}

async function apiPost(action, payload) {
  const res = await fetch(`${API_URL}?action=${action}`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload)
  });
  return res.json();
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
  reader.onload = async (event) => {
    try {
      const imported = JSON.parse(event.target.result);
      if (Array.isArray(imported)) {
        await apiPost("import_json", imported);
        await fetchFoldersFromDB();
        alert("Të dhënat u importuan në databazën SQL me sukses!");
      } else {
        alert("Skedari JSON nuk është i vlefshëm.");
      }
    } catch {
      alert("Gabim gjatë importimit të JSON.");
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
    foldersList.innerHTML = `<p class="muted-text">Nuk u gjet asnjë rezultat për "${escapeHTML(searchInput.value)}".</p>`;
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

// Create Folder Modal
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

createFolderForm.addEventListener("submit", async (e) => {
  e.preventDefault();
  const payload = {
    name: document.getElementById("clientNameInput").value.trim(),
    car: document.getElementById("clientCarInput").value.trim(),
    serial: document.getElementById("clientSerialInput").value.trim(),
    date: document.getElementById("clientDateInput").value
  };

  const result = await apiPost("create_folder", payload);
  closeFolderModal();
  await fetchFoldersFromDB();
  if (result.id) openFolder(result.id);
});

window.deleteFolder = async function (event, folderId) {
  event.stopPropagation();
  if (!confirm("A jeni i sigurt që doni të fshini këtë follder?")) return;
  await apiPost("delete_folder", { id: folderId });
  await fetchFoldersFromDB();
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
                    `<span class="chip-green">✓ <strong>${escapeHTML(item.name)}</strong>${item.value ? " (" + escapeHTML(item.value) + ")" : ""}</span>`
                )
                .join("")}
            </div>
          </div>
        `
          : "";

      const extraBlock =
        visit.extraItems.length > 0
          ? `
          <div class="chips-wrap" style="margin-top: 8px;">
            ${visit.extraItems
              .map(
                (ex) =>
                  `<span class="chip-amber">+ <strong>${escapeHTML(ex.name)},</strong> (${escapeHTML(ex.unit)})</span>`
              )
              .join("")}
          </div>
        `
          : "";

      const priceBlock =
        visit.priceParts || visit.priceTotal
          ? `
          <div class="visit-price-footer">
            ${visit.priceParts ? `<span>Qmimi i pjesëve: <strong>${escapeHTML(visit.priceParts)}</strong></span>` : ""}
            ${visit.priceTotal ? `<span>TOTALI: <strong style="color:var(--amber-text);">${escapeHTML(visit.priceTotal)}</strong></span>` : ""}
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
          ${priceBlock}
        </div>
      `;
    })
    .join("");
}

window.deleteVisit = async function (visitId) {
  if (!confirm("A jeni i sigurt që doni të fshini këtë vizitë?")) return;
  await apiPost("delete_visit", { id: visitId });
  await fetchFoldersFromDB();
};

// Open Service Registration Modal
document.getElementById("openServiceModalBtn").addEventListener("click", () => {
  document.getElementById("visitDateInput").value = getTodayISO();
  document.getElementById("visitKmInput").value = "";
  document.getElementById("pricePartsInput").value = "";
  document.getElementById("priceTotalInput").value = "";
  tempExtraItems = [];
  renderExtraTags();

  standardItemsGrid.innerHTML = DEFAULT_SERVICE_ITEMS.map(
    (item) => `
    <div class="compact-checklist-box">
      <label class="compact-check-label">
        <input type="checkbox" class="srv-checkbox" data-id="${item.id}" />
        <span>${item.name}</span>
      </label>
      ${
        item.placeholder
          ? `<input type="text" class="oil-grade-input srv-value" data-id="${item.id}" placeholder="${item.placeholder}" />`
          : ""
      }
    </div>
  `
  ).join("");

  updateCheckedCounter();
  document.querySelectorAll(".srv-checkbox").forEach((cb) => {
    cb.addEventListener("change", updateCheckedCounter);
  });

  serviceModal.classList.remove("hidden");
});

function updateCheckedCounter() {
  const checkedCount = document.querySelectorAll(".srv-checkbox:checked").length;
  checkedCounterBadge.textContent = `✓ ${checkedCount}/6`;
}

// Extra Items Logic
document.getElementById("addExtraItemBtn").addEventListener("click", () => {
  const nameInp = document.getElementById("extraNameInput");
  const unitInp = document.getElementById("extraUnitInput");

  const name = nameInp.value.trim();
  if (!name) return;

  tempExtraItems.push({
    name,
    unit: unitInp.value.trim() || "copë"
  });

  nameInp.value = "";
  renderExtraTags();
});

function renderExtraTags() {
  extraTagsContainer.innerHTML = tempExtraItems
    .map(
      (item, index) => `
      <span class="chip-amber">
        + <strong>${escapeHTML(item.name)},</strong> (${escapeHTML(item.unit)})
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

serviceForm.addEventListener("submit", async (e) => {
  e.preventDefault();
  if (!activeFolderId) return;

  const servisItems = [];
  DEFAULT_SERVICE_ITEMS.forEach((item) => {
    const checkbox = document.querySelector(`.srv-checkbox[data-id="${item.id}"]`);
    if (checkbox && checkbox.checked) {
      const valInput = document.querySelector(`.srv-value[data-id="${item.id}"]`);
      const extraVal = valInput ? valInput.value.trim() : "";
      servisItems.push({ name: item.name, value: extraVal });
    }
  });

  if (servisItems.length === 0 && tempExtraItems.length === 0) {
    alert("Zgjidhni të paktën një pikë servisi ose shtoni një send ekstra.");
    return;
  }

  const payload = {
    folder_id: activeFolderId,
    date: document.getElementById("visitDateInput").value,
    time: getCurrentTimeHHMM(),
    km: document.getElementById("visitKmInput").value.trim(),
    servisItems,
    extraItems: [...tempExtraItems],
    priceParts: document.getElementById("pricePartsInput").value.trim(),
    priceTotal: document.getElementById("priceTotalInput").value.trim()
  };

  await apiPost("add_visit", payload);
  serviceModal.classList.add("hidden");
  await fetchFoldersFromDB();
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
fetchFoldersFromDB();

/* =========================================================
   Avena – JavaScript
   Ky skedar ngarkohet në çdo faqe. Ka pesë pjesë të ndara:
     A. Kërkimi i produkteve (faqet e departamenteve)
     B. Validimi i fushave (përdoret nga profili)
     C. Kuizi "Zbuloni llojin e lëkurës" (mirembajtja-e-lekures.html)
     D. Profili i klientit (profil.html)
     E. Shporta (të gjitha faqet)
   Çdo pjesë fillon vetëm nëse elementet e saj ekzistojnë në faqe.
   ========================================================= */


/* =========================================================
   A. KËRKIMI I PRODUKTEVE
   ========================================================= */

// Marrim elementet që na duhen nga faqja (me id-të e tyre)
const fushaKerkimit = document.getElementById("fusha-kerkimit");
const butoniShfaqTeGjitha = document.getElementById("butoni-shfaq-te-gjitha");
const mesazhiKerkimit = document.getElementById("mesazhi-kerkimit");

// Funksioni kërkon produktet sipas titullit
function kerkoProduktet() {
  // 1. Lexojmë tekstin e shkruar, heqim hapësirat anash dhe e bëjmë me shkronja të vogla
  const teksti = fushaKerkimit.value.trim().toLowerCase();

  // 2. Marrim të gjitha kartelat e produkteve
  const kartelat = document.querySelectorAll(".produkt");

  // 3. Numërojmë sa kartela mbeten të dukshme
  let sasiaEGjetur = 0;

  // 4. Kontrollojmë çdo kartelë një nga një
  kartelat.forEach(function (kartela) {
    const titulli = kartela.querySelector(".produkt-titulli").textContent.toLowerCase();

    if (titulli.includes(teksti)) {
      kartela.hidden = false; // titulli përmban tekstin → e shfaqim
      sasiaEGjetur++;
    } else {
      kartela.hidden = true; // nuk e përmban → e fshehim
    }
  });

  // 5. Nëse nuk u gjet asnjë, shfaqim mesazhin; përndryshe e fshehim
  mesazhiKerkimit.hidden = sasiaEGjetur > 0;
}

// Funksioni pastron kërkimin dhe i kthen të gjitha kartelat
function shfaqTeGjithaProduktet() {
  fushaKerkimit.value = ""; // fshijmë tekstin e kërkimit
  kerkoProduktet();         // me tekst bosh, çdo titull "përputhet"
  fushaKerkimit.focus();    // e kthejmë kursorin te fusha
}

// Lidhim funksionet me ngjarjet, vetëm nëse kjo faqe ka kërkim
if (fushaKerkimit) {
  fushaKerkimit.addEventListener("input", kerkoProduktet); // "input" = sa herë shkruhet një shkronjë
  butoniShfaqTeGjitha.addEventListener("click", shfaqTeGjithaProduktet);
}


/* =========================================================
   B. VALIDIMI I FUSHAVE
   ========================================================= */

// Shfaq një mesazh gabimi poshtë fushës dhe e ngjyros kufirin
function shfaqGabim(idFushes, mesazhi) {
  const fusha = document.getElementById(idFushes);
  const vendiGabimit = document.getElementById("gabim-" + idFushes);
  vendiGabimit.textContent = mesazhi;
  fusha.classList.add("fushe-gabim");
  fusha.setAttribute("aria-invalid", "true");
}

// Fshin mesazhin e gabimit kur fusha është në rregull
function pastroGabim(idFushes) {
  const fusha = document.getElementById(idFushes);
  const vendiGabimit = document.getElementById("gabim-" + idFushes);
  vendiGabimit.textContent = "";
  fusha.classList.remove("fushe-gabim");
  fusha.removeAttribute("aria-invalid");
}

// Emri: të paktën 3 karaktere pas trim() dhe pa numra
function validoEmrin() {
  const emri = document.getElementById("emri").value.trim();

  if (emri.length < 3) {
    shfaqGabim("emri", "Emri duhet të ketë të paktën 3 karaktere.");
    return false;
  }
  if (/\d/.test(emri)) { // \d = çdo shifër nga 0 deri 9
    shfaqGabim("emri", "Emri nuk duhet të përmbajë numra.");
    return false;
  }
  pastroGabim("emri");
  return true;
}

// Email: kontrollojmë formatin emer@domen.ext
function validoEmailin() {
  const email = document.getElementById("email").value.trim();
  // Shprehja do: disa karaktere pa hapësirë e pa @, pastaj @, pastaj domeni, pika dhe të paktën 2 shkronja
  const formatiEmailit = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;

  if (email === "") {
    shfaqGabim("email", "Shkruani email-in.");
    return false;
  }
  if (!formatiEmailit.test(email)) {
    shfaqGabim("email", "Email-i nuk është në formatin e duhur, p.sh. emri@shembull.com.");
    return false;
  }
  pastroGabim("email");
  return true;
}

// Departamenti: nuk lejohet opsioni bosh "Zgjidhni"
function validoDepartamentin() {
  const departamenti = document.getElementById("departamenti").value;

  if (departamenti === "") {
    shfaqGabim("departamenti", "Zgjidhni një departament.");
    return false;
  }
  pastroGabim("departamenti");
  return true;
}

// Adresa: të paktën 5 karaktere dhe të paktën një shkronjë (p.sh. "Rruga e Lisave 12, Prishtinë")
function validoAdresen() {
  const adresa = document.getElementById("adresa").value.trim();

  if (adresa.length < 5) {
    shfaqGabim("adresa", "Adresa duhet të ketë të paktën 5 karaktere.");
    return false;
  }
  if (!/\p{L}/u.test(adresa)) { // \p{L} = çdo shkronjë (përfshirë ë, ç)
    shfaqGabim("adresa", "Adresa duhet të përmbajë edhe shkronja, jo vetëm numra.");
    return false;
  }
  pastroGabim("adresa");
  return true;
}

// Telefoni: vetëm shifra, nga 8 deri në 12
function validoTelefonin() {
  const telefoni = document.getElementById("telefoni").value.trim();
  const vetemShifra = /^\d{8,12}$/; // nga fillimi (^) deri në fund ($): 8 deri 12 shifra

  if (!vetemShifra.test(telefoni)) {
    shfaqGabim("telefoni", "Telefoni duhet të ketë vetëm shifra, nga 8 deri në 12.");
    return false;
  }
  pastroGabim("telefoni");
  return true;
}


/* =========================================================
   C. KUIZI "ZBULONI LLOJIN E LËKURËS"
   ========================================================= */

// 10 pyetjet. "grupi" tregon çfarë mat secila pyetje.
const pyetjet = [
  { teksti: "Sa shpesh ju shkëlqen fytyra (sidomos balli dhe hunda) në mesditë?", grupi: "yndyre" },
  { teksti: "Sa shpesh ju dalin puçrra ose pika të zeza?", grupi: "yndyre" },
  { teksti: "Sa të dukshme janë poret në hundë dhe në faqe?", grupi: "yndyre" },
  { teksti: "Sa shpesh ju duhet ta fshini fytyrën me letër sepse ndihet e yndyrshme?", grupi: "yndyre" },
  { teksti: "Sa shpesh ju skuqet ose ju djeg lëkura pas një produkti të ri?", grupi: "sensitive" },
  { teksti: "Sa shpesh ju kruhet ose ju acarohet lëkura nga era, i ftohti ose dielli?", grupi: "sensitive" },
  { teksti: "Sa shpesh ju shfaqen njolla të kuqe pa ndonjë arsye të qartë?", grupi: "sensitive" },
  { teksti: "Sa shpesh ndiheni lëkurën të tendosur pasi lani fytyrën?", grupi: "thatesi" },
  { teksti: "Sa shpesh ju zhvishet ose ju bën lëkura si krunde?", grupi: "thatesi" },
  { teksti: "Sa shpesh keni nevojë për krem sepse lëkura ndihet e ashpër?", grupi: "thatesi" }
];

// Këtu ruajmë përgjigjet (vetëm në kujtesën e faqes, jo në localStorage)
let pergjigjet = [];
let pyetjaAktuale = 0; // indeksi i pyetjes që shfaqet (0 = e para)

// Elementet e kuizit
const butoniHapKuizin = document.getElementById("butoni-hap-kuizin");
const sfondiKuizit = document.getElementById("sfondi-kuizit");
const butoniMbyllKuizin = document.getElementById("butoni-mbyll-kuizin");
const butoniMbrapa = document.getElementById("butoni-mbrapa");
const butoniVazhdo = document.getElementById("butoni-vazhdo");
const butoniRifillo = document.getElementById("butoni-rifillo");
const pjesaPyetjeve = document.getElementById("pjesa-pyetjeve");
const pjesaRezultatit = document.getElementById("pjesa-rezultatit");
const gabimKuizi = document.getElementById("gabim-kuizi");

// Hap pop-up-in dhe fillon nga pyetja e parë
function hapKuizin() {
  fillojKuizinNgaFillimi();
  sfondiKuizit.hidden = false;
  butoniMbyllKuizin.focus(); // fokusi kalon brenda pop-up-it
}

// Mbyll pop-up-in dhe e kthen fokusin te butoni i madh
function mbyllKuizin() {
  sfondiKuizit.hidden = true;
  butoniHapKuizin.focus();
}

// Fshin përgjigjet dhe shfaq pyetjen 1
function fillojKuizinNgaFillimi() {
  pergjigjet = [];
  pyetjaAktuale = 0;
  pjesaRezultatit.hidden = true;
  pjesaPyetjeve.hidden = false;
  shfaqPyetjen();
}

// Shfaq pyetjen aktuale, numrin e saj dhe shiritin e përparimit
function shfaqPyetjen() {
  const pyetja = pyetjet[pyetjaAktuale];
  document.getElementById("teksti-pyetjes").textContent = pyetja.teksti;
  document.getElementById("numri-pyetjes").textContent =
    "Pyetja " + (pyetjaAktuale + 1) + " nga " + pyetjet.length;

  // Shiriti: p.sh. pyetja 3 nga 10 → 30%
  const perqindja = ((pyetjaAktuale + 1) / pyetjet.length) * 100;
  document.getElementById("shiriti-mbushja").style.width = perqindja + "%";

  // Nëse kjo pyetje është përgjigjur më parë (kur kthehemi Mbrapa), e shënojmë sërish
  const opsionet = document.querySelectorAll('input[name="pergjigja"]');
  opsionet.forEach(function (opsioni) {
    opsioni.checked = Number(opsioni.value) === pergjigjet[pyetjaAktuale];
  });

  gabimKuizi.textContent = "";
  butoniMbrapa.disabled = pyetjaAktuale === 0; // te pyetja e parë s'ka "Mbrapa"
  butoniVazhdo.textContent = pyetjaAktuale === pyetjet.length - 1 ? "Shiko rezultatin" : "Vazhdo";
}

// Kthen vlerën e zgjedhur (1 deri 5), ose null nëse s'është zgjedhur asgjë
function merrPergjigjenEZgjedhur() {
  const eZgjedhura = document.querySelector('input[name="pergjigja"]:checked');
  if (eZgjedhura === null) {
    return null;
  }
  return Number(eZgjedhura.value);
}

// Butoni "Vazhdo": ruan përgjigjen dhe kalon te pyetja tjetër ose te rezultati
function shkoTePyetjaTjeter() {
  const vlera = merrPergjigjenEZgjedhur();
  if (vlera === null) {
    gabimKuizi.textContent = "Zgjidhni një numër nga 1 deri në 5 për të vazhduar.";
    return;
  }

  pergjigjet[pyetjaAktuale] = vlera;

  if (pyetjaAktuale < pyetjet.length - 1) {
    pyetjaAktuale++;
    shfaqPyetjen();
  } else {
    shfaqRezultatin();
  }
}

// Butoni "Mbrapa": kthehet një pyetje pas
function shkoTePyetjaMeParshme() {
  // Ruajmë edhe përgjigjen e pyetjes aktuale, nëse është zgjedhur
  const vlera = merrPergjigjenEZgjedhur();
  if (vlera !== null) {
    pergjigjet[pyetjaAktuale] = vlera;
  }

  if (pyetjaAktuale > 0) {
    pyetjaAktuale--;
    shfaqPyetjen();
  }
}

// Llogarit mesataren e përgjigjeve për një grup (p.sh. "yndyre")
function llogaritMesataren(grupi) {
  let shuma = 0;
  let sasia = 0;
  pyetjet.forEach(function (pyetja, indeksi) {
    if (pyetja.grupi === grupi) {
      shuma = shuma + pergjigjet[indeksi];
      sasia++;
    }
  });
  return shuma / sasia;
}

/*
  SI LLOGARITET REZULTATI
  - Çdo përgjigje ka vlerë nga 1 (aspak) deri 5 (gjithmonë).
  - Për secilin grup gjejmë mesataren:
      yndyra       = (shuma e 4 pyetjeve) / 4
      sensitiviteti = (shuma e 3 pyetjeve) / 3
      thatësia     = (shuma e 3 pyetjeve) / 3
    Mesatarja përdoret sepse grupet kanë numër të ndryshëm pyetjesh;
    kështu të tria krahasohen në të njëjtën shkallë 1–5.
  - Kufiri 3.5 do të thotë "më shumë se ndonjëherë", pra "shpesh".
  - Rendi i kontrollit:
      1. Sensitiviteti ≥ 3.5 → "sensitive" (kontrollohet i pari,
         sepse lëkura sensitive kërkon më shumë kujdes).
      2. Yndyra ≥ 3.5 dhe më e madhe se thatësia → "e yndyrshme".
      3. Thatësia ≥ 3.5 dhe më e madhe se yndyra → "e thatë".
      4. Përndryshe (asnjë grup s'del qartë, ose yndyra dhe thatësia
         janë njësoj) → "normale / e përzier".
*/
function percaktoLlojinELekures() {
  const yndyra = llogaritMesataren("yndyre");
  const sensitiviteti = llogaritMesataren("sensitive");
  const thatesia = llogaritMesataren("thatesi");
  const kufiri = 3.5;

  if (sensitiviteti >= kufiri) {
    return "sensitive";
  }
  if (yndyra >= kufiri && yndyra > thatesia) {
    return "yndyrshme";
  }
  if (thatesia >= kufiri && thatesia > yndyra) {
    return "thate";
  }
  return "normale";
}

// Teksti që shfaqet për çdo lloj lëkure
const pershkrimetELekures = {
  thate: {
    emri: "Lëkurë e thatë",
    pershkrimi: "Lëkura juaj ka nevojë për shumë lagështi. Provoni kremin hidratues me ceramide dhe serumin me acid hialuronik, dhe shmangni ujin shumë të nxehtë."
  },
  normale: {
    emri: "Lëkurë normale / e përzier",
    pershkrimi: "Lëkura juaj është përgjithësisht e balancuar, ndoshta pak më e yndyrshme në ball dhe hundë. Mjafton pastrim i butë, hidratim i lehtë dhe krem dielli çdo ditë."
  },
  yndyrshme: {
    emri: "Lëkurë e yndyrshme",
    pershkrimi: "Lëkura juaj prodhon më shumë yndyrë. Provoni xhelin pastrues për lëkurë të yndyrshme dhe kremra të lehtë që nuk i bllokojnë poret."
  },
  sensitive: {
    emri: "Lëkurë sensitive",
    pershkrimi: "Lëkura juaj acarohet lehtë. Zgjidhni produkte pa parfum, si uji micelar për lëkurë sensitive, dhe provoni çdo produkt të ri në një zonë të vogël."
  }
};

// Fsheh pyetjet dhe shfaq rezultatin
function shfaqRezultatin() {
  const lloji = percaktoLlojinELekures();
  document.getElementById("rezultati-lloji").textContent = pershkrimetELekures[lloji].emri;
  document.getElementById("rezultati-pershkrimi").textContent = pershkrimetELekures[lloji].pershkrimi;

  pjesaPyetjeve.hidden = true;
  pjesaRezultatit.hidden = false;
  butoniRifillo.focus();
}

// Mbyll pop-up-in me tastin Esc
function mbyllMeEsc(ngjarja) {
  if (ngjarja.key === "Escape" && !sfondiKuizit.hidden) {
    mbyllKuizin();
  }
}

// Lidhim ngjarjet vetëm nëse jemi në faqen mirembajtja-e-lekures.html
if (butoniHapKuizin) {
  butoniHapKuizin.addEventListener("click", hapKuizin);
  butoniMbyllKuizin.addEventListener("click", mbyllKuizin);
  butoniVazhdo.addEventListener("click", shkoTePyetjaTjeter);
  butoniMbrapa.addEventListener("click", shkoTePyetjaMeParshme);
  butoniRifillo.addEventListener("click", fillojKuizinNgaFillimi);
  document.addEventListener("keydown", mbyllMeEsc);
}


/* =========================================================
   D. PROFILI I KLIENTIT (profil.html)
   Ruhet me localStorage, vetëm në shfletuesin e klientit.
   Pa fjalëkalim: nuk ka server dhe nuk ka login të vërtetë.
   ========================================================= */

const formulariProfilit = document.getElementById("formulari-profilit");
const mesazhiProfilit = document.getElementById("mesazhi-profilit");
const butoniFshijProfilin = document.getElementById("butoni-fshij-profilin");
const celesiProfilit = "avena-profili";
const fushatEProfilit = ["emri", "email", "telefoni", "departamenti", "adresa"];

function shfaqMesazhinEProfilit(teksti) {
  mesazhiProfilit.textContent = teksti;
  mesazhiProfilit.hidden = false;
}

// Nëse profili ekziston, i mbushim fushat me të dhënat e ruajtura
function ngarkoProfilin() {
  let profili = null;
  try {
    profili = JSON.parse(localStorage.getItem(celesiProfilit));
  } catch (gabimi) {
    return; // ruajtja e bllokuar ose e dhënë e prishur → fillojmë nga e para
  }
  if (!profili) {
    return;
  }
  fushatEProfilit.forEach(function (id) {
    document.getElementById(id).value = profili[id] || "";
  });
  butoniFshijProfilin.hidden = false;
  shfaqMesazhinEProfilit("Mirë se erdhët, " + profili.emri + "! (Demonstrim: profili është ruajtur vetëm në këtë shfletues.)");
}

function ruajProfilin(ngjarja) {
  ngjarja.preventDefault();

  const emriOk = validoEmrin();
  const emailiOk = validoEmailin();
  const telefoniOk = validoTelefonin();
  const departamentiOk = validoDepartamentin();
  const adresaOk = validoAdresen();

  if (!(emriOk && emailiOk && telefoniOk && departamentiOk && adresaOk)) {
    mesazhiProfilit.hidden = true;
    formulariProfilit.querySelector(".fushe-gabim").focus();
    return;
  }

  const profili = {};
  fushatEProfilit.forEach(function (id) {
    profili[id] = document.getElementById(id).value.trim();
  });

  try {
    localStorage.setItem(celesiProfilit, JSON.stringify(profili));
  } catch (gabimi) {
    shfaqMesazhinEProfilit("Profili nuk u ruajt: shfletuesi e ka bllokuar ruajtjen.");
    return;
  }
  butoniFshijProfilin.hidden = false;
  shfaqMesazhinEProfilit("Profili u ruajt, " + profili.emri + ". Kjo është vetëm demonstrim: të dhënat ruhen vetëm në këtë shfletues dhe nuk dërgohen askund.");
}

function fshijProfilin() {
  localStorage.removeItem(celesiProfilit);
  formulariProfilit.reset();
  fushatEProfilit.forEach(pastroGabim);
  butoniFshijProfilin.hidden = true;
  shfaqMesazhinEProfilit("Profili u fshi nga ky shfletues (demonstrim).");
}

if (formulariProfilit) {
  formulariProfilit.addEventListener("submit", ruajProfilin);
  butoniFshijProfilin.addEventListener("click", fshijProfilin);
  ngarkoProfilin();
}


/* =========================================================
   E. SHPORTA (sessionStorage)
   Ruhet kur kalojmë nga një faqe në tjetrën (në të njëjtin tab)
   dhe zbrazet kur bëhet refresh ose mbyllet tabi.
   ========================================================= */

const celesiShportes = "avena-shporta"; // Emri i çelësit ku ruhet shporta në sessionStorage
const butoniShporta = document.getElementById("butoni-shporta"); // Butoni në meny që hap pop-up-in e shportës
const numriShportes = document.getElementById("numri-shportes"); // <span> brenda butonit ku shfaqet numri total i produkteve
const sfondiShportes = document.getElementById("sfondi-shportes"); // Sfondi/mbështjellësi i pop-up-it që e shfaq ose fsheh shportën
const listaShportes = document.getElementById("lista-shportes"); // Lista <ul> ku shtohen rreshtat e produkteve në shportë
const shportaBosh = document.getElementById("shporta-bosh"); // Teksti "Shporta është bosh." që fshihet kur ka produkte
const totaliShportes = document.getElementById("totali-shportes"); // Rreshti i totalit që shfaqet vetëm kur shporta nuk është bosh
const vleraTotalit = document.getElementById("vlera-totalit"); // Elementi ku shkruhet shuma totale (p.sh. "12,50 €")
const butoniZbrazShporten = document.getElementById("butoni-zbraz-shporten"); // Butoni që fshin të gjitha produktet nga shporta
const butoniBlejTani = document.getElementById("butoni-blej-tani"); // Butoni që kryen blerjen (demonstrim) dhe zbraz shportën
const pjesaShportes = document.getElementById("pjesa-shportes"); // Kontejneri kryesor me listën, totalin dhe butonat e shportës
const pjesaBlerjes = document.getElementById("pjesa-blerjes"); // Pamja e konfirmimit të blerjes pas klikimit te "Blej tani"
const butoniMbyllBlerjen = document.getElementById("butoni-mbyll-blerjen"); // Butoni "Mbyll" te mesazhi i suksesit për të mbyllur pop-up-in

// Nëse faqja u rifreskua, shporta zbrazet
const navigimi = performance.getEntriesByType("navigation")[0];
if (navigimi && navigimi.type === "reload") {
  sessionStorage.removeItem(celesiShportes);
}

// Lexon shportën nga sessionStorage; kthen listë bosh nëse nuk ka asgjë
function lexoShporten() {
  try {
    const shporta = JSON.parse(sessionStorage.getItem(celesiShportes));
    return Array.isArray(shporta) ? shporta : [];
  } catch (gabimi) {
    return [];
  }
}

function ruajShporten(shporta) {
  try {
    sessionStorage.setItem(celesiShportes, JSON.stringify(shporta));
  } catch (gabimi) {
    // ruajtja e bllokuar → shporta nuk ruhet, por faqja vazhdon të punojë
  }
}

// 12.5 → "12,50 €"
function formatoCmimin(numri) {
  return numri.toFixed(2).replace(".", ",") + " €";
}

// "34,90 €" → 34.9
function lexoCmimin(teksti) {
  return parseFloat(teksti.replace(/[^\d,]/g, "").replace(",", "."));
}

function krijoButonin(teksti, etiketa, funksioni) {
  const butoni = document.createElement("button");
  butoni.type = "button";
  butoni.textContent = teksti;
  butoni.setAttribute("aria-label", etiketa);
  butoni.addEventListener("click", funksioni);
  return butoni;
}

// Ndryshon sasinë e një produkti (+1 ose -1); në 0 e heq nga shporta
function ndryshoSasine(emri, ndryshimi) {
  const shporta = lexoShporten();
  const produkti = shporta.find(function (rreshti) {
    return rreshti.emri === emri;
  });
  if (!produkti) {
    return;
  }
  produkti.sasia += ndryshimi;
  ruajShporten(shporta.filter(function (rreshti) {
    return rreshti.sasia > 0;
  }));
  shfaqShporten();
}

function hiqNgaShporta(emri) {
  ruajShporten(lexoShporten().filter(function (rreshti) {
    return rreshti.emri !== emri;
  }));
  shfaqShporten();
}

// Rindërton numrin në meny dhe listën në pop-up
function shfaqShporten() {
  const shporta = lexoShporten();
  let totalSasia = 0;
  let totali = 0;

  listaShportes.innerHTML = "";
  shporta.forEach(function (rreshti) {
    totalSasia += rreshti.sasia;
    totali += rreshti.cmimi * rreshti.sasia;

    const li = document.createElement("li");

    const emri = document.createElement("span");
    emri.className = "shporta-emri";
    emri.textContent = rreshti.emri;

    const cmimi = document.createElement("span");
    cmimi.className = "shporta-cmimi";
    cmimi.textContent = formatoCmimin(rreshti.cmimi * rreshti.sasia);

    const sasia = document.createElement("span");
    sasia.className = "shporta-sasia";
    const numri = document.createElement("span");
    numri.textContent = rreshti.sasia;
    sasia.appendChild(krijoButonin("−", "Hiq një " + rreshti.emri, function () {
      ndryshoSasine(rreshti.emri, -1);
    }));
    sasia.appendChild(numri);
    sasia.appendChild(krijoButonin("+", "Shto një " + rreshti.emri, function () {
      ndryshoSasine(rreshti.emri, 1);
    }));

    const hiq = krijoButonin("Hiq", "Hiq " + rreshti.emri + " nga shporta", function () {
      hiqNgaShporta(rreshti.emri);
    });
    hiq.className = "shporta-hiq";

    li.append(emri, cmimi, sasia, hiq);
    listaShportes.appendChild(li);
  });

  numriShportes.textContent = totalSasia;
  vleraTotalit.textContent = formatoCmimin(totali);
  shportaBosh.hidden = shporta.length > 0;
  totaliShportes.hidden = shporta.length === 0;
  butoniZbrazShporten.hidden = shporta.length === 0;
  butoniBlejTani.hidden = shporta.length === 0;
}

// Shton produktin e kartelës në shportë (ose rrit sasinë nëse ekziston)
function shtoNeShporte(ngjarja) {
  const butoni = ngjarja.currentTarget;
  const kartela = butoni.closest(".produkt");
  const emri = kartela.querySelector(".produkt-titulli").textContent.trim();
  const cmimi = lexoCmimin(kartela.querySelector(".cmimi").textContent);

  const shporta = lexoShporten();
  const produkti = shporta.find(function (rreshti) {
    return rreshti.emri === emri;
  });
  if (produkti) {
    produkti.sasia++;
  } else {
    shporta.push({ emri: emri, cmimi: cmimi, sasia: 1 });
  }
  ruajShporten(shporta);
  shfaqShporten();

  // Konfirmim i shkurtër te butoni
  butoni.textContent = "U shtua ✓";
  setTimeout(function () {
    butoni.textContent = "Shto në shportë";
  }, 1200);
}

function hapShporten() {
  shfaqShporten();
  pjesaShportes.hidden = false; // gjithmonë hapet te shporta, jo te mesazhi i blerjes
  pjesaBlerjes.hidden = true;
  sfondiShportes.hidden = false;
}

function mbyllShporten() {
  sfondiShportes.hidden = true;
  butoniShporta.focus();
}

function zbrazShporten() {
  ruajShporten([]);
  shfaqShporten();
}

// "Blej tani": zbraz shportën dhe tregon mesazhin e suksesit (vetëm demonstrim, pa pagesë)
function kryejBlerjen() {
  zbrazShporten();
  pjesaShportes.hidden = true;
  pjesaBlerjes.hidden = false;
  butoniMbyllBlerjen.focus();
}

if (butoniShporta) {
  butoniBlejTani.addEventListener("click", kryejBlerjen);
  butoniMbyllBlerjen.addEventListener("click", mbyllShporten);
  document.querySelectorAll(".shto-ne-shporte").forEach(function (butoni) {
    butoni.addEventListener("click", shtoNeShporte);
  });
  butoniShporta.addEventListener("click", hapShporten);
  document.getElementById("butoni-mbyll-shporten").addEventListener("click", mbyllShporten);
  butoniZbrazShporten.addEventListener("click", zbrazShporten);
  // Mbyllet edhe me Esc ose me klikim mbi prapavijë
  document.addEventListener("keydown", function (ngjarja) {
    if (ngjarja.key === "Escape" && !sfondiShportes.hidden) {
      mbyllShporten();
    }
  });
  sfondiShportes.addEventListener("click", function (ngjarja) {
    if (ngjarja.target === sfondiShportes) {
      mbyllShporten();
    }
  });
  // Kur kthehemi me butonin "mbrapa" të shfletuesit, rifreskojmë numrin
  window.addEventListener("pageshow", shfaqShporten);
  shfaqShporten();
}

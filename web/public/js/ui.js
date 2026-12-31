// Outils d'affichage.

/** Gabarit HTML : toute valeur insérée est échappée, sauf si elle vient elle-même de html``. */
class Html { constructor(texte) { this.texte = texte; } toString() { return this.texte; } }
function html(morceaux, ...valeurs) {
  const formater = (v) => {
    if (v instanceof Html) return v.texte;
    if (Array.isArray(v)) return v.map(formater).join("");
    if (v === null || v === undefined || v === false) return "";
    return String(v).replace(/[&<>"']/g, (c) => `&#${c.charCodeAt(0)};`);
  };
  return new Html(morceaux.reduce((a, m, i) => a + m + (i < valeurs.length ? formater(valeurs[i]) : ""), ""));
}

const $ = (selecteur, racine = document) => racine.querySelector(selecteur);
const $$ = (selecteur, racine = document) => [...racine.querySelectorAll(selecteur)];
const tnd = (montant) => Math.round(montant).toLocaleString("fr-FR") + " TND";
const dateFr = (d) => new Date(d).toLocaleDateString("fr-FR", { day: "numeric", month: "long", year: "numeric" });

function toast(texte, erreur = false) {
  const t = document.createElement("div");
  t.className = "toast" + (erreur ? " erreur" : "");
  t.textContent = texte;
  $("#toasts").append(t);
  setTimeout(() => t.remove(), erreur ? 7000 : 4500);
}

/** Exécute une action ; l'erreur éventuelle s'affiche en notification. */
async function essayer(action, bouton) {
  if (bouton) bouton.disabled = true;
  try { await action(); } catch (e) { toast(e.message, true); }
  finally { if (bouton) bouton.disabled = false; }
}

// ---------- Illustrations (dessins SVG, aucune image externe) ----------

const MONUMENTS = {
  Paris: '<path d="M200 45l8 60 14 45 24 60h-20l-12-32h-28l-12 32h-20l24-60 14-45zM188 155h24l-9-35h-6z"/>',
  Istanbul: '<path d="M140 210v-60h120v60zM150 150a50 45 0 0 1 100 0zM197 92h6v18h-6zM105 210V75l7-18 7 18v135zM281 210V75l7-18 7 18v135z"/>',
  Rome: '<path d="M110 210V112q90-35 180 0v98h-22v-30a11 14 0 0 0-22 0v30h-20v-30a11 14 0 0 0-22 0v30h-20v-30a11 14 0 0 0-22 0v30h-20v-30a11 14 0 0 0-22 0v30zM132 150h22v-20a11 12 0 0 0-22 0zm43-4h22v-20a11 12 0 0 0-22 0zm43 0h22v-20a11 12 0 0 0-22 0z"/>',
  Madrid: '<path d="M120 210V100h35v-30l15-25 15 25v30h30v-30l15-25 15 25v30h35v110h-65v-45a15 18 0 0 0-30 0v45z"/>',
  Dubai: '<path d="M196 30h8v30l8 20v50l10 25v55h-44v-55l10-25V80l8-20zM120 210v-70h30v70zM250 210v-95l30 20v75z"/>',
  Barcelone: '<path d="M130 210v-80q10-90 20 0v80zm35 0V95q14-100 28 0v115zm43 0V95q14-100 28 0v115zm42 0v-80q10-90 20 0v80z"/>'
};
const CIELS = { Paris: ["#dbe7f6", "#f6d9c4"], Istanbul: ["#e6def5", "#f8d5b0"], Rome: ["#fdebc8", "#f4c7ab"],
  Madrid: ["#fbe0d0", "#f7c9c0"], Dubai: ["#fdeccb", "#cfe5f2"], Barcelone: ["#d4eef0", "#fbe3c2"] };

/** vue : 0 = monument, 1 = hôtel, 2 = voiture. */
function illustration(ville, vue = 0) {
  const [haut, bas] = CIELS[ville] || ["#dbe7f6", "#eef1f6"];
  const id = "c" + Math.random().toString(36).slice(2, 8);
  const fenetres = [0, 1, 2, 3].flatMap((l) => [0, 1, 2, 3].map((c) =>
      `<rect x="${152 + c * 26}" y="${75 + l * 28}" width="15" height="17" rx="2" fill="#fbe3c2"/>`)).join("");
  const dessins = [
    `<g fill="#1f4e79">${MONUMENTS[ville] || '<circle cx="200" cy="140" r="50"/>'}</g>`,
    `<rect x="138" y="55" width="124" height="155" rx="6" fill="#1f4e79"/>${fenetres}<rect x="185" y="185" width="30" height="25" fill="#f2994a"/>`,
    `<path d="M95 180q5-30 38-32l30-38q6-7 16-7h62q11 0 18 9l24 33 26 6q14 4 14 20v19H95z" fill="#1f4e79"/>
     <path d="M172 145l23-28h24v28zm57 0v-28h16l20 28z" fill="#dbe7f6"/>
     <circle cx="143" cy="192" r="22" fill="#163a5c" stroke="#fff" stroke-width="7"/>
     <circle cx="273" cy="192" r="22" fill="#163a5c" stroke="#fff" stroke-width="7"/>`
  ];
  return new Html(`<svg viewBox="0 0 400 240" role="img" aria-label="Illustration">
    <defs><linearGradient id="${id}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="${haut}"/><stop offset="1" stop-color="${bas}"/></linearGradient></defs>
    <rect width="400" height="240" fill="url(#${id})"/><circle cx="325" cy="55" r="26" fill="#f2994a"/>
    <path d="M45 62h60a14 14 0 0 0-16-19 22 22 0 0 0-40 6 8 8 0 0 0-4 13z" fill="#fff" opacity=".8"/>
    ${dessins[vue]}<rect y="210" width="400" height="30" fill="#163a5c" opacity=".18"/></svg>`);
}

// ---------- Offres : un vol, avec les hôtels et voitures de la ville d'arrivée ----------

/** Les articles "complet" ou "en panne" servent aux démonstrations : jamais proposés par défaut. */
const disponible = (x) => !x.panneConfirmation &&
    (x.placesDisponibles ?? x.chambresDisponibles ?? x.vehiculesDisponibles) > 0;

function composerOffres({ vols, hotels, voitures }) {
  return vols.filter(disponible).flatMap((vol) => {
    const h = hotels.filter((x) => x.ville === vol.destination && disponible(x)).sort((a, b) => a.prixNuit - b.prixNuit);
    const v = voitures.filter((x) => x.ville === vol.destination && disponible(x)).sort((a, b) => a.prixJour - b.prixJour);
    return h.length && v.length ? [{ vol, hotels: h, voitures: v,
      aPartirDe: vol.prix + 3 * (h[0].prixNuit + v[0].prixJour) }] : [];
  });
}

function carteOffre(o) {
  const aime = Favoris.contient(o.vol.id);
  return html`<article class="offre">
    <div class="visuel">${illustration(o.vol.destination)}
      <span class="etiquette">Vol + hôtel + voiture</span>
      <button class="coeur" data-favori="${o.vol.id}" aria-label="${aime ? "Retirer des" : "Ajouter aux"} favoris">${aime ? "♥" : "♡"}</button>
    </div>
    <div class="corps">
      <span class="discret">${o.vol.depart} → ${o.vol.destination} · ${dateFr(o.vol.dateDepart)}</span>
      <h3>Séjour à ${o.vol.destination}</h3>
      <span class="discret">3 nuits · ${o.hotels[0].nom} · ${o.voitures[0].modele}</span>
      <div class="bas">
        <span class="prix">${tnd(o.aPartirDe)} <small>/ pers.</small></span>
        <a class="btn contour petit" href="#/offre/${o.vol.id}">Voir</a>
      </div>
    </div></article>`;
}

function bandeau(titre, texte) {
  return html`<div class="hero petit"><div class="conteneur"><h1>${titre}</h1><p>${texte}</p></div></div>`;
}

function etatVide(texte, lien = "#/offres", libelle = "Voir les destinations") {
  return html`<div class="panneau vide"><p>${texte}</p><a class="btn orange" href="${lien}">${libelle}</a></div>`;
}

const options = (liste, libelle, choisi) => liste.map((x) =>
    html`<option value="${x.id}" ${x.id === choisi ? new Html("selected") : ""}>${libelle(x)}</option>`);

const demo = (x) => x.panneConfirmation ? " (démo : panne)" :
    (x.placesDisponibles ?? x.chambresDisponibles ?? x.vehiculesDisponibles) === 0 ? " (démo : complet)" : "";

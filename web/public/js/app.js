// Navigation : l'adresse après # choisit la page (ex. #/offre/1).

const PAGES = { "": pageAccueil, offres: pageOffres, offre: pageOffre, favoris: pageFavoris, simulateur: pageSimulateur,
  contact: pageContact, reserver: pageReserver, voyages: pageVoyages, voyage: pageVoyage, compte: pageCompte, admin: pageAdmin };
let affichage = 0;

function menu(page) {
  const active = { offre: "offres", reserver: "offres", voyage: "voyages" }[page] ?? page;
  const liens = [["", "Accueil"], ["offres", "Destinations"], ["simulateur", "Simulateur"], ["contact", "Contact"],
    ["favoris", "Favoris"], ...(Session.jeton ? [["voyages", "Mes voyages"]] : []),
    ...(Session.estAdmin ? [["admin", "Admin"]] : []), ["compte", Session.jeton ? "Profil" : "Connexion"]];
  const nombre = Favoris.liste().length;
  $("#nav").innerHTML = html`${liens.map(([cle, texte]) => html`<a href="#/${cle}" class="${cle === active ? "actif" : ""}">${texte}${
      cle === "favoris" && nombre ? html`<span class="pastille">${nombre}</span>` : ""}</a>`)}`;
}

async function router() {
  const [chemin, requete] = location.hash.replace(/^#\/?/, "").split("?");
  const [page, id] = chemin.split("/");
  const numero = ++affichage;
  menu(page);
  $("#nav").classList.remove("ouvert");
  $("#modale").hidden = true;
  const zone = document.createElement("div");
  // La page précédente reste affichée pendant le chargement ; une navigation plus récente l'emporte
  const racine = $("#page");
  if (racine.dataset.route !== location.hash) window.scrollTo(0, 0);
  racine.dataset.route = location.hash;
  racine.replaceChildren(zone);
  zone.innerHTML = html`<div class="conteneur"><section class="bloc discret">Chargement…</section></div>`;
  try {
    await (PAGES[page] || pageAccueil)(zone, id, new URLSearchParams(requete));
  } catch (e) {
    if (numero !== affichage) return;
    zone.innerHTML = html`<div class="conteneur"><section class="bloc">${etatVide(e.message, "#/", "Retour à l'accueil")}</section></div>`;
  }
  menu(location.hash.replace(/^#\/?/, "").split(/[/?]/)[0]);
}

function modale(contenu) {
  const m = $("#modale");
  m.innerHTML = html`<div class="panneau">${contenu}<button class="btn contour petit" data-fermer>Fermer</button></div>`;
  m.hidden = false;
}

document.addEventListener("click", (e) => {
  const coeur = e.target.closest("[data-favori]");
  if (coeur) {
    const id = Number(coeur.dataset.favori);
    Favoris.basculer(id);
    const aime = Favoris.contient(id);
    coeur.textContent = coeur.dataset.texte ? (aime ? "♥ Dans mes favoris" : "♡ Ajouter aux favoris") : aime ? "♥" : "♡";
    toast(aime ? "Ajouté aux favoris" : "Retiré des favoris");
    if (location.hash.startsWith("#/favoris")) router();
    else menu(location.hash.replace(/^#\/?/, "").split(/[/?]/)[0]);
  }
  if (e.target.id === "modale" || e.target.closest("[data-fermer]")) $("#modale").hidden = true;
});
document.addEventListener("keydown", (e) => { if (e.key === "Escape") $("#modale").hidden = true; });
$("#menu").onclick = () => $("#menu").setAttribute("aria-expanded", $("#nav").classList.toggle("ouvert"));
window.addEventListener("hashchange", router);
router();

// Accès aux API REST (nginx transmet /api/<service>/... au bon service) et état de la session.
const Session = {
  jeton: sessionStorage.getItem("jeton"),
  /** Contenu du JWT, en lecture seule : ce sont les services qui le vérifient. */
  get utilisateur() {
    if (!this.jeton) return null;
    const partie = this.jeton.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
    return JSON.parse(new TextDecoder().decode(Uint8Array.from(atob(partie), (c) => c.charCodeAt(0))));
  },
  get estAdmin() { return this.utilisateur?.role === "ADMIN"; },
  ouvrir(jeton) { this.jeton = jeton; sessionStorage.setItem("jeton", jeton); },
  fermer() { this.jeton = null; sessionStorage.removeItem("jeton"); }
};

async function api(methode, chemin, corps, entetes = {}) {
  if (corps) entetes["Content-Type"] = "application/json";
  if (Session.jeton) entetes["Authorization"] = "Bearer " + Session.jeton;
  const reponse = await fetch("/api/" + chemin,
      { method: methode, headers: entetes, body: corps ? JSON.stringify(corps) : undefined });
  const donnees = await reponse.json().catch(() => ({}));
  if (!reponse.ok) {
    if (reponse.status === 401 && Session.jeton) {
      Session.fermer();
      location.hash = "#/compte";
    }
    throw new Error(donnees.erreur || "Erreur HTTP " + reponse.status);
  }
  return donnees;
}

/** Vols (SOAP, via la façade REST de voyage-service), hôtels et voitures. */
async function chargerCatalogue() {
  const [vols, hotels, voitures] = await Promise.all(
      [api("GET", "voyage/offres/vols"), api("GET", "hotel/hotels"), api("GET", "voiture/voitures")]);
  return { vols, hotels, voitures };
}

/** Favoris gardés dans le navigateur. */
const Favoris = {
  liste() { return JSON.parse(localStorage.getItem("favoris") || "[]"); },
  contient(id) { return this.liste().includes(id); },
  basculer(id) {
    const liste = this.contient(id) ? this.liste().filter((x) => x !== id) : [...this.liste(), id];
    localStorage.setItem("favoris", JSON.stringify(liste));
  }
};

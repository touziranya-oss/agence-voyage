// Espace client : compte, réservation avec suivi en direct, mes voyages, facture.

const CARTES = [["4111111111111111", "Carte valide"], ["4000000000000002", "Fonds insuffisants"],
  ["4000000000000069", "Carte invalide"], ["4000000000000119", "Timeout, débit effectué"],
  ["4000000000000135", "Timeout au 1er essai"], ["4000000000000127", "Banque muette"],
  ["4000000000000143", "Annulation du paiement impossible"]];

/** Déduit l'état des cinq étapes à partir du journal de la saga. */
function etapes(v) {
  const j = v?.journal || [];
  const a = (motif) => j.some((l) => motif.test(l));
  const liste = [
    ["Réservation", a(/Réservation voiture : OK/), a(/Réservation .* : ÉCHEC/)],
    ["Paiement", a(/Paiement : autorisé/), a(/REFUSÉ|Statut du paiement inconnu|Paiement (non|jamais)/)],
    ["Validation", a(/Confirmation voiture : OK/), a(/Confirmation : ÉCHEC/)],
    ["Facture", a(/Facture .* générée/), a(/Facture non générée/)],
    ["E-mail", a(/VoyageConfirme publié/), false]];
  let courante = v?.statut === "EN_ATTENTE" || !v;
  return liste.map(([nom, ok, ko]) => {
    let etat = ok ? "ok" : ko ? "ko" : "";
    if (!etat && courante) { etat = "cours"; courante = false; }
    return [nom, etat];
  });
}

function suivi(v) {
  const classe = (l) => /ÉCHEC|REFUSÉ|TRAITEMENT_MANUEL/.test(l) ? "echec" : /Compensation|ANNULE/.test(l) ? "comp" : "";
  return html`<ol class="etapes">${etapes(v).map(([nom, etat], i) => html`<li class="${etat}" data-n="${i + 1}">${nom}</li>`)}</ol>
    ${v ? html`<p><span class="statut ${v.statut}">${v.statut}</span> <b>${v.reference}</b> · ${tnd(v.montantTotal)}</p>
      ${v.motif ? html`<p class="discret">${v.motif}</p>` : ""}
      <ul class="journal">${v.journal.map((l) => html`<li class="${classe(l)}">${l}</li>`)}</ul>`
    : html`<p class="discret">Envoi de la demande…</p>`}`;
}

async function pageReserver(racine, _, params) {
  if (!Session.jeton) {
    sessionStorage.setItem("retour", location.hash);
    location.hash = "#/compte";
    return;
  }
  const { vols, hotels, voitures } = await chargerCatalogue();
  const n = (cle, defaut) => Number(params.get(cle)) || defaut;
  racine.innerHTML = html`${bandeau("Réserver votre voyage", "Vol, hôtel et voiture en une seule demande")}
    <div class="conteneur"><section class="bloc deux">
      <form id="reservation" class="panneau">
        <label>Vol <select name="volId">${options(vols, (v) => `${v.destination} · ${v.numero} · ${dateFr(v.dateDepart)} · ${tnd(v.prix)}${demo(v)}`, n("vol"))}</select></label>
        <label>Hôtel <select name="hotelId">${options(hotels, (h) => `${h.ville} · ${h.nom} · ${tnd(h.prixNuit)}/nuit${demo(h)}`, n("hotel"))}</select></label>
        <label>Voiture <select name="voitureId">${options(voitures, (v) => `${v.ville} · ${v.modele} · ${tnd(v.prixJour)}/jour${demo(v)}`, n("voiture"))}</select></label>
        <div class="ligne"><label>Nuits <input name="nombreNuits" type="number" min="1" max="30" value="${n("nuits", 3)}" required></label>
          <label>Voyageurs <input name="passagers" type="number" min="1" max="9" value="${n("pax", 1)}" required></label></div>
        <label>Carte bancaire de test <select name="numeroCarte">${CARTES.map(([c, l]) => html`<option value="${c}">${l} · •••• ${c.slice(12)}</option>`)}</select></label>
        <div class="rangee fin"><span>Total à payer</span><span class="prix" id="total"></span></div>
        <button class="btn orange large">Confirmer et payer</button>
        <p class="discret">Choisissez une autre carte pour voir comment la saga gère les pannes.</p>
      </form>
      <div class="panneau collant"><h3>Suivi en direct</h3><div id="suivi"><p class="discret">Les étapes s'afficheront ici.</p></div></div>
    </section></div>`;
  const f = $("#reservation");
  const demande = () => ({
    volId: Number(f.volId.value), hotelId: Number(f.hotelId.value), voitureId: Number(f.voitureId.value),
    nombreNuits: Number(f.nombreNuits.value), passagers: Number(f.passagers.value), numeroCarte: f.numeroCarte.value
  });
  const calculer = () => {
    const d = demande();
    $("#total").textContent = tnd(vols.find((v) => v.id === d.volId).prix * d.passagers
        + (hotels.find((h) => h.id === d.hotelId).prixNuit + voitures.find((v) => v.id === d.voitureId).prixJour) * d.nombreNuits);
  };
  f.oninput = calculer;
  calculer();
  f.onsubmit = (e) => {
    e.preventDefault();
    essayer(() => reserverEnDirect(demande()), e.submitter);
  };
}

/** POST /voyages répond à la fin de la saga : pendant ce temps on relit le voyage pour montrer l'avancement. */
async function reserverEnDirect(demande) {
  const zone = $("#suivi");
  zone.innerHTML = suivi(null);
  if (window.innerWidth < 900) zone.scrollIntoView();
  const connus = new Set((await api("GET", "voyage/voyages")).map((v) => v.id));
  const moi = Number(Session.utilisateur.sub);
  let fini = false;
  const observer = async () => {
    while (!fini && zone.isConnected) {
      const nouveau = (await api("GET", "voyage/voyages")).find((v) => !connus.has(v.id) && v.clientId === moi);
      if (nouveau && !fini) zone.innerHTML = suivi(nouveau);
      await new Promise((r) => setTimeout(r, 500));
    }
  };
  observer().catch(() => { /* le résultat final sera affiché par la réponse du POST */ });
  try {
    // Une clé par envoi : un renvoi de la même requête ne crée pas deux voyages
    const voyage = await api("POST", "voyage/voyages", demande,
        { "Idempotency-Key": Date.now() + "-" + Math.random().toString(16).slice(2) });
    fini = true;
    zone.innerHTML = html`${suivi(voyage)}<p><a class="btn petit" href="#/voyage/${voyage.id}">Ouvrir ce voyage</a></p>`;
    toast(voyage.statut === "CONFIRME" ? "Voyage confirmé, bon séjour !" : "Voyage " + voyage.statut.toLowerCase().replace("_", " "),
        voyage.statut !== "CONFIRME");
  } finally {
    fini = true;
  }
}

async function pageVoyages(racine) {
  if (!Session.jeton) { location.hash = "#/compte"; return; }
  const [liste, cat] = await Promise.all([api("GET", "voyage/voyages"), chargerCatalogue()]);
  const moi = Number(Session.utilisateur.sub);
  const miens = liste.filter((v) => v.clientId === moi).reverse();
  let filtre = "";
  racine.innerHTML = html`${bandeau("Mes voyages", "Suivez, consultez ou annulez vos réservations")}
    <div class="conteneur"><section class="bloc">
      <div class="puces">${[["", "Tous"], ["CONFIRME", "Confirmés"], ["ANNULE", "Annulés"], ["TRAITEMENT_MANUEL", "En traitement"]].map(
          ([v, l]) => html`<button class="puce ${v === "" ? "actif" : ""}" data-filtre="${v}">${l}</button>`)}</div>
      <div id="liste"></div></section></div>`;
  const afficher = () => {
    const choisis = miens.filter((v) => !filtre || v.statut === filtre);
    $("#liste").innerHTML = choisis.length ? choisis.map((v) => {
      const vol = cat.vols.find((x) => x.id === v.volId);
      return html`<article class="voyage">${illustration(vol?.destination)}
        <div><span class="statut ${v.statut}">${v.statut}</span><h3>${vol ? "Séjour à " + vol.destination : "Voyage"}</h3>
          <span class="discret">${v.reference} · réservé le ${dateFr(v.dateCreation)} · ${v.nombreNuits} nuit(s) · ${v.passagers} voyageur(s)</span></div>
        <div class="droite-texte"><div class="prix">${tnd(v.montantTotal)}</div><a class="btn contour petit" href="#/voyage/${v.id}">Détails</a></div>
      </article>`;
    }).join("") : etatVide("Aucun voyage ici.");
  };
  $$("[data-filtre]", racine).forEach((b) => b.onclick = () => {
    filtre = b.dataset.filtre;
    $$("[data-filtre]", racine).forEach((x) => x.classList.toggle("actif", x === b));
    afficher();
  });
  afficher();
}

async function pageVoyage(racine, id) {
  if (!Session.jeton) { location.hash = "#/compte"; return; }
  const [v, cat] = await Promise.all([api("GET", "voyage/voyages/" + Number(id)), chargerCatalogue()]);
  const vol = cat.vols.find((x) => x.id === v.volId);
  const hotel = cat.hotels.find((x) => x.id === v.hotelId);
  const voiture = cat.voitures.find((x) => x.id === v.voitureId);
  racine.innerHTML = html`${bandeau(vol ? "Séjour à " + vol.destination : "Voyage", `Mes voyages / ${v.reference}`)}
    <div class="conteneur"><section class="bloc deux">
      <div class="panneau">${suivi(v)}</div>
      <div class="panneau collant">
        <div class="prix grand">${tnd(v.montantTotal)}</div>
        <p><b>${vol?.numero}</b> · ${vol && dateFr(vol.dateDepart)}<br>${hotel?.nom} · ${v.nombreNuits} nuit(s)<br>${voiture?.modele} · ${v.passagers} voyageur(s)</p>
        ${v.statut === "CONFIRME" ? html`<button class="btn large" data-a="facture">Voir la facture</button>
          <button class="btn contour large" data-a="email">Voir l'e-mail envoyé</button>` : ""}
        ${v.statut === "CONFIRME" || v.statut === "TRAITEMENT_MANUEL" ? html`<button class="btn danger large" data-a="annuler">Annuler le voyage</button>` : ""}
        ${v.statut === "TRAITEMENT_MANUEL" && Session.estAdmin ? html`<button class="btn orange large" data-a="reprise">Reprendre le dossier</button>` : ""}
      </div></section></div>`;
  const actions = {
    facture: async () => {
      const f = await api("GET", `voyage/voyages/${v.id}/facture`);
      modale(html`<h3>Facture ${f.numero}</h3><p class="discret">VoyaTN · émise le ${dateFr(f.dateEmission)} · ${f.clientEmail}</p>
        <div class="rangee"><span>${f.libelle}</span><span>${tnd(f.montant)}</span></div>
        <div class="rangee fin"><span>Total payé</span><span>${tnd(f.montant)}</span></div>
        <p><button class="btn" onclick="window.print()">Imprimer / PDF</button></p>`);
    },
    email: async () => {
      const recus = await api("GET", "notification/notifications?reference=" + encodeURIComponent(v.reference));
      if (!recus.length) return toast("E-mail pas encore reçu, réessayez dans quelques secondes.", true);
      modale(html`<h3>${recus[0].sujet}</h3><p class="discret">À ${recus[0].destinataire} (envoi simulé)</p><p>${recus[0].contenu}</p>`);
    },
    annuler: async () => {
      if (!confirm("Annuler ce voyage ?")) return;
      await api("DELETE", "voyage/voyages/" + v.id);
      toast("Annulation traitée");
      await router();
    },
    reprise: async () => {
      const r = await api("PUT", `voyage/voyages/${v.id}/reprise`);
      toast("Dossier repris : " + r.statut);
      await router();
    }
  };
  $$("[data-a]", racine).forEach((b) => b.onclick = () => essayer(actions[b.dataset.a], b));
}

async function pageCompte(racine) {
  if (Session.jeton) return pageProfil(racine);
  racine.innerHTML = html`${bandeau("Mon compte", "Connectez-vous pour réserver")}
    <div class="conteneur"><section class="bloc quatre">
      <form id="connexion" class="panneau"><h3>Connexion</h3>
        <label>E-mail <input name="email" type="email" value="sami@demo.tn" required></label>
        <label>Mot de passe <input name="motDePasse" type="password" value="secret123" required></label>
        <button class="btn large">Se connecter</button>
        <p class="discret">Démonstration : sami@demo.tn, facture.retry@demo.tn, facture.panne@demo.tn (secret123) ; admin@agence.tn (admin123).</p>
      </form>
      <form id="inscription" class="panneau"><h3>Créer un compte</h3>
        <label>Nom <input name="nom" required></label><label>E-mail <input name="email" type="email" required></label>
        <label>Mot de passe <input name="motDePasse" type="password" minlength="6" required></label>
        <button class="btn orange large">S'inscrire</button>
      </form>
    </section></div>`;
  const connecter = async (email, motDePasse) => {
    Session.ouvrir((await api("POST", "client/auth/login", { email, motDePasse })).token);
    toast("Bienvenue !");
    const retour = sessionStorage.getItem("retour");
    sessionStorage.removeItem("retour");
    location.hash = retour || (Session.estAdmin ? "#/admin" : "#/");
  };
  $("#connexion").onsubmit = (e) => {
    e.preventDefault();
    const f = e.target;
    essayer(() => connecter(f.email.value, f.motDePasse.value), e.submitter);
  };
  $("#inscription").onsubmit = (e) => {
    e.preventDefault();
    const champs = Object.fromEntries(new FormData(e.target));
    essayer(async () => {
      await api("POST", "client/clients", champs);
      await connecter(champs.email, champs.motDePasse);
    }, e.submitter);
  };
}

async function pageProfil(racine) {
  const id = Session.utilisateur.sub;
  const client = await api("GET", "client/clients/" + id);
  racine.innerHTML = html`${bandeau("Mon profil", client.email)}
    <div class="conteneur"><section class="bloc deux">
      <form id="profil" class="panneau">
        <label>Nom <input name="nom" value="${client.nom}" required></label>
        <label>Nouveau mot de passe (facultatif) <input name="motDePasse" type="password" minlength="6" autocomplete="new-password"></label>
        <button class="btn">Enregistrer</button>
      </form>
      <div class="panneau">
        <p><a class="btn contour large" href="#/voyages">Mes voyages</a></p>
        <button class="btn large" id="deconnexion">Se déconnecter</button>
        ${Session.estAdmin ? "" : html`<button class="btn danger large" id="supprimer">Supprimer mon compte</button>`}
      </div></section></div>`;
  $("#profil").onsubmit = (e) => {
    e.preventDefault();
    const f = e.target;
    essayer(async () => {
      await api("PUT", "client/clients/" + id, { nom: f.nom.value, motDePasse: f.motDePasse.value || null });
      f.motDePasse.value = "";
      toast("Profil mis à jour");
    }, e.submitter);
  };
  const sortir = () => { Session.fermer(); location.hash = "#/"; };
  $("#deconnexion").onclick = sortir;
  const supprimer = $("#supprimer");
  if (supprimer) supprimer.onclick = () => essayer(async () => {
    if (!confirm("Supprimer définitivement ce compte ?")) return;
    await api("DELETE", "client/clients/" + id);
    toast("Compte supprimé");
    sortir();
  }, supprimer);
}

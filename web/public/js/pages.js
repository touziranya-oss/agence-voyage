// Pages publiques : accueil, destinations, détail, favoris, simulateur, contact.

async function pageAccueil(racine) {
  const cat = await chargerCatalogue();
  const offres = composerOffres(cat);
  const villes = [...new Set(offres.map((o) => o.vol.destination))];
  racine.innerHTML = html`
    <div class="hero"><div class="conteneur deux">
      <div>
        <h1>Votre voyage complet, sans stress.</h1>
        <p>Réservez le vol, l'hôtel et la voiture en une seule fois. Si une étape échoue, tout est annulé automatiquement.</p>
        <div class="stats">
          <div><b>${offres.length}</b><span>offres</span></div>
          <div><b>${villes.length}</b><span>destinations</span></div>
          <div><b>${tnd(Math.min(...offres.map((o) => o.aPartirDe)))}</b><span>dès</span></div>
        </div>
      </div>
      <form id="recherche" class="panneau">
        <h3>Recherche rapide</h3>
        <label>Destination <select name="ville"><option value="">Toutes</option>${villes.map((v) => html`<option>${v}</option>`)}</select></label>
        <label>Budget max par personne (TND) <input name="budget" type="number" min="0" step="50" value="1500"></label>
        <button class="btn orange large">Rechercher</button>
      </form>
    </div></div>
    <div class="conteneur">
      <section class="bloc"><h2>Offres à la une</h2><div class="grille">${offres.slice(0, 3).map(carteOffre)}</div></section>
      <section class="bloc"><h2>Comment ça marche</h2><div class="quatre">
        ${[["Choisissez", "Une destination, un hôtel et une voiture."],
           ["Réservez", "Les trois sont bloqués pour vous."],
           ["Payez", "La banque autorise, puis tout est confirmé."],
           ["Partez", "Facture et e-mail de confirmation."]].map(([t, d], i) =>
            html`<div class="panneau"><div class="numero">${i + 1}</div><h3>${t}</h3><span class="discret">${d}</span></div>`)}
      </div></section>
      <div class="bandeau"><div><h3>Vous voyagez à plusieurs ?</h3><span>Estimez le budget de chaque voyageur.</span></div>
        <a class="btn orange" href="#/simulateur">Ouvrir le simulateur</a></div>
    </div>`;
  $("#recherche").onsubmit = (e) => {
    e.preventDefault();
    const f = e.target;
    location.hash = `#/offres?ville=${encodeURIComponent(f.ville.value)}&budget=${Number(f.budget.value) || ""}`;
  };
}

async function pageOffres(racine, _, params) {
  const offres = composerOffres(await chargerCatalogue());
  const villes = [...new Set(offres.map((o) => o.vol.destination))];
  const max = Math.ceil(Math.max(...offres.map((o) => o.aPartirDe)) / 100) * 100;
  const initial = { ville: params.get("ville") || "", budget: Math.min(Number(params.get("budget")) || max, max), tri: "" };
  const filtres = { ...initial };
  racine.innerHTML = html`${bandeau("Toutes les destinations", "Filtrez par ville et par budget")}
    <div class="conteneur"><section class="bloc filtres-page">
      <aside class="panneau collant">
        <label>Destination <select id="fVille"><option value="">Toutes</option>${villes.map((v) => html`<option>${v}</option>`)}</select></label>
        <label>Budget max : <b id="vBudget"></b><input id="fBudget" type="range" min="0" max="${max}" step="50"></label>
        <label>Trier par <select id="fTri"><option value="">Pertinence</option><option value="croissant">Prix croissant</option>
          <option value="decroissant">Prix décroissant</option><option value="date">Date de départ</option></select></label>
        <button id="raz" class="btn contour large">Réinitialiser</button>
      </aside>
      <div><h3 id="nombre"></h3><div class="grille" id="liste"></div></div>
    </section></div>`;
  const tris = { croissant: (a, b) => a.aPartirDe - b.aPartirDe, decroissant: (a, b) => b.aPartirDe - a.aPartirDe,
    date: (a, b) => a.vol.dateDepart.localeCompare(b.vol.dateDepart) };
  const appliquer = () => {
    const liste = offres.filter((o) => (!filtres.ville || o.vol.destination === filtres.ville) && o.aPartirDe <= filtres.budget);
    if (tris[filtres.tri]) liste.sort(tris[filtres.tri]);
    $("#vBudget").textContent = tnd(filtres.budget);
    $("#nombre").textContent = `${liste.length} offre(s) trouvée(s)`;
    $("#liste").innerHTML = liste.map(carteOffre).join("");
  };
  const remplir = () => { $("#fVille").value = filtres.ville; $("#fBudget").value = filtres.budget; $("#fTri").value = filtres.tri; appliquer(); };
  $("#fVille").onchange = (e) => { filtres.ville = e.target.value; appliquer(); };
  $("#fBudget").oninput = (e) => { filtres.budget = Number(e.target.value); appliquer(); };
  $("#fTri").onchange = (e) => { filtres.tri = e.target.value; appliquer(); };
  $("#raz").onclick = () => { Object.assign(filtres, { ville: "", budget: max, tri: "" }); remplir(); };
  remplir();
}

async function pageOffre(racine, id) {
  const offres = composerOffres(await chargerCatalogue());
  const o = offres.find((x) => x.vol.id === Number(id));
  if (!o) { racine.innerHTML = html`<div class="conteneur"><section class="bloc">${etatVide("Offre introuvable.")}</section></div>`; return; }
  const ville = o.vol.destination;
  const vues = [`${ville}`, "Votre hôtel", "Votre voiture"];
  racine.innerHTML = html`
    ${bandeau(`Séjour à ${ville}`, `Accueil / Destinations / ${o.vol.depart} → ${ville} · vol ${o.vol.numero}`)}
    <div class="conteneur"><section class="bloc deux">
      <div>
        <div class="carrousel"><div id="vue"></div>
          <button class="fleche gauche" data-pas="-1" aria-label="Précédent">‹</button>
          <button class="fleche droite" data-pas="1" aria-label="Suivant">›</button><div class="points" id="points"></div></div>
        <section class="bloc"><h2>Caractéristiques</h2><div class="faits">
          <div><small>Départ</small>${dateFr(o.vol.dateDepart)}</div><div><small>Vol</small>${o.vol.numero}</div>
          <div><small>Prix du vol</small>${tnd(o.vol.prix)}</div><div><small>Places restantes</small>${o.vol.placesDisponibles}</div>
        </div></section>
        <section class="bloc"><h2>Inclus dans votre séjour</h2><ul class="coches">
          <li>Vol ${o.vol.depart} – ${ville}</li><li>Chambre d'hôtel</li><li>Voiture de location</li>
          <li>Paiement sécurisé (simulé)</li><li>Facture électronique</li><li>Annulation depuis votre espace</li></ul></section>
      </div>
      <form id="choix" class="panneau collant">
        <div class="prix grand" id="prix"></div><span class="discret" id="parPersonne"></span>
        <label>Hôtel <select name="hotel">${options(o.hotels, (h) => `${h.nom} · ${tnd(h.prixNuit)}/nuit`)}</select></label>
        <label>Voiture <select name="voiture">${options(o.voitures, (v) => `${v.modele} · ${tnd(v.prixJour)}/jour`)}</select></label>
        <div class="ligne"><label>Nuits <input name="nuits" type="number" min="1" max="30" value="3" required></label>
          <label>Voyageurs <input name="pax" type="number" min="1" max="9" value="1" required></label></div>
        <button class="btn orange large">Réserver ce voyage</button>
        <button type="button" class="btn large" id="simuler">Simuler le budget</button>
        <button type="button" class="btn contour large" data-favori="${o.vol.id}" data-texte="oui">${Favoris.contient(o.vol.id) ? "♥ Dans mes favoris" : "♡ Ajouter aux favoris"}</button>
      </form>
    </section>
    <section class="bloc"><h2>Autres destinations</h2><div class="grille">${offres.filter((x) => x !== o).slice(0, 3).map(carteOffre)}</div></section></div>`;
  let vue = 0;
  const montrer = () => {
    $("#vue").innerHTML = illustration(ville, vue);
    $("#points").textContent = [0, 1, 2].map((i) => (i === vue ? "●" : "○")).join("");
    $("#vue svg").setAttribute("aria-label", vues[vue]);
  };
  $$("[data-pas]", racine).forEach((b) => b.onclick = () => { vue = (vue + Number(b.dataset.pas) + 3) % 3; montrer(); });
  const f = $("#choix");
  const lire = () => ({ vol: o.vol.id, hotel: Number(f.hotel.value), voiture: Number(f.voiture.value),
    nuits: Number(f.nuits.value) || 1, pax: Number(f.pax.value) || 1 });
  const calculer = () => {
    const c = lire();
    const total = o.vol.prix * c.pax + (o.hotels.find((h) => h.id === c.hotel).prixNuit
        + o.voitures.find((v) => v.id === c.voiture).prixJour) * c.nuits;
    $("#prix").innerHTML = html`${tnd(total)} <small>au total</small>`;
    $("#parPersonne").textContent = `≈ ${tnd(total / c.pax)} par personne`;
  };
  f.oninput = calculer;
  f.onsubmit = (e) => { e.preventDefault(); location.hash = "#/reserver?" + new URLSearchParams(lire()); };
  $("#simuler").onclick = () => { location.hash = "#/simulateur?" + new URLSearchParams(lire()); };
  montrer();
  calculer();
}

async function pageFavoris(racine) {
  const offres = composerOffres(await chargerCatalogue()).filter((o) => Favoris.contient(o.vol.id));
  racine.innerHTML = html`${bandeau("Mes favoris", "Vos séjours gardés dans ce navigateur")}
    <div class="conteneur"><section class="bloc">${offres.length
      ? html`<div class="grille">${offres.map(carteOffre)}</div>` : etatVide("Aucun favori pour le moment.")}</section></div>`;
}

async function pageSimulateur(racine, _, params) {
  const { vols, hotels, voitures } = await chargerCatalogue();
  const listes = { vol: vols.filter(disponible), hotel: hotels.filter(disponible), voiture: voitures.filter(disponible) };
  racine.innerHTML = html`${bandeau("Simulateur de budget", "Estimez ce que chaque voyageur paiera")}
    <div class="conteneur"><section class="bloc deux">
      <form id="sim" class="panneau">
        <label>Vol <select name="vol">${options(listes.vol, (v) => `${v.destination} · ${v.numero} · ${tnd(v.prix)}`, Number(params.get("vol")))}</select></label>
        <div class="ligne"><label>Hôtel <select name="hotel"></select></label><label>Voiture <select name="voiture"></select></label></div>
        <div class="ligne"><label>Nuits <input name="nuits" type="number" min="1" max="30" value="${Number(params.get("nuits")) || 3}"></label>
          <label>Dépenses par jour et par personne (TND) <input name="jour" type="number" min="0" value="60"></label></div>
        <h3>Voyageurs</h3>
        <div class="compteur"><button type="button" data-pax="-1">−</button><b id="pax"></b><button type="button" data-pax="1">+</button></div>
        <a class="btn orange" id="reserverSim">Réserver ce voyage</a>
      </form>
      <div class="panneau sombre collant" id="bilan"></div>
    </section></div>`;
  const f = $("#sim");
  let pax = Math.min(Math.max(Number(params.get("pax")) || 2, 1), 9);
  const remplirVille = (hotel, voiture) => {
    const ville = listes.vol.find((v) => v.id === Number(f.vol.value)).destination;
    f.hotel.innerHTML = options(listes.hotel.filter((h) => h.ville === ville), (h) => `${h.nom} · ${tnd(h.prixNuit)}`, hotel).join("");
    f.voiture.innerHTML = options(listes.voiture.filter((v) => v.ville === ville), (v) => `${v.modele} · ${tnd(v.prixJour)}`, voiture).join("");
  };
  const calculer = () => {
    $("#pax").textContent = pax;
    const vol = listes.vol.find((v) => v.id === Number(f.vol.value));
    const h = listes.hotel.find((x) => x.id === Number(f.hotel.value));
    const v = listes.voiture.find((x) => x.id === Number(f.voiture.value));
    const nuits = Math.min(Math.max(Number(f.nuits.value) || 1, 1), 30);
    const postes = [["Vols", vol.prix * pax, "#f2994a"], ["Hôtel", (h?.prixNuit || 0) * nuits, "#5bc0eb"],
      ["Voiture", (v?.prixJour || 0) * nuits, "#fde74c"], ["Sur place", (Number(f.jour.value) || 0) * nuits * pax, "#9bc53d"]];
    const total = postes.reduce((s, p) => s + p[1], 0);
    const agence = total - postes[3][1];
    $("#bilan").innerHTML = html`<span>Part de chaque voyageur</span><div class="total">${tnd(total / pax)}</div>
      ${postes.map(([n, m]) => html`<div class="rangee"><span>${n}</span><span>${tnd(m)}</span></div>`)}
      <div class="rangee fin"><span>Budget total</span><span>${tnd(total)}</span></div>
      <div class="barre">${postes.map(([, m, c]) => html`<span style="width:${total ? (100 * m) / total : 0}%;background:${c}"></span>`)}</div>
      <div class="legende">${postes.map(([n, , c]) => html`<span><i style="background:${c}"></i>${n}</span>`)}</div>
      <p class="discret">Payé à l'agence : ${tnd(agence)}. Les dépenses sur place sont une estimation.</p>`;
    if (h && v) $("#reserverSim").href = "#/reserver?" + new URLSearchParams({ vol: vol.id, hotel: h.id, voiture: v.id, nuits, pax });
    else $("#reserverSim").removeAttribute("href");
  };
  f.vol.onchange = () => { remplirVille(); calculer(); };
  f.oninput = calculer;
  f.onsubmit = (e) => e.preventDefault();
  $$("[data-pax]", racine).forEach((b) => b.onclick = () => { pax = Math.min(Math.max(pax + Number(b.dataset.pax), 1), 9); calculer(); });
  remplirVille(Number(params.get("hotel")), Number(params.get("voiture")));
  calculer();
}

async function pageContact(racine) {
  const faq = [
    ["Que se passe-t-il si l'hôtel est complet ?", "La réservation du vol est annulée automatiquement et rien n'est débité."],
    ["Puis-je annuler un voyage confirmé ?", "Oui, depuis « Mes voyages » : le paiement et les réservations sont annulés."],
    ["Que signifie « traitement manuel » ?", "Une étape n'a pas pu aboutir automatiquement. Un administrateur reprend le dossier."],
    ["Le paiement est-il réel ?", "Non, la banque est simulée : utilisez uniquement les cartes de test proposées."]];
  racine.innerHTML = html`${bandeau("Contact & FAQ", "Une question ? Écrivez-nous ou consultez la FAQ")}
    <div class="conteneur"><section class="bloc deux">
      <form id="contact" class="panneau">
        <div class="ligne"><label>Nom <input name="nom" maxlength="100" required></label><label>E-mail <input name="email" type="email" required></label></div>
        <label>Sujet <input name="sujet" maxlength="150"></label>
        <label>Message <textarea name="message" rows="6" maxlength="500" required></textarea></label>
        <div class="droite-texte discret"><span id="compte">0</span> / 500</div>
        <button class="btn orange">Envoyer le message</button>
      </form>
      <div class="panneau">
        ${[["Adresse", "Hammam Sousse, Tunisie"], ["E-mail", "contact@voyatn.tn"], ["Horaires", "Lun–Ven · 9h–18h"]].map(
            ([t, v]) => html`<p><span class="discret">${t}</span><br><b>${v}</b></p>`)}
      </div>
    </section>
    <section class="bloc faq"><h2>Questions fréquentes</h2>
      ${faq.map(([q, r], i) => html`<details ${i === 0 ? new Html("open") : ""}><summary>${q}</summary><p class="discret">${r}</p></details>`)}
    </section></div>`;
  const f = $("#contact");
  f.message.oninput = () => { $("#compte").textContent = f.message.value.length; };
  f.onsubmit = (e) => {
    e.preventDefault();
    essayer(async () => {
      await api("POST", "notification/contact", Object.fromEntries(new FormData(f)));
      f.reset();
      $("#compte").textContent = "0";
      toast("Message envoyé, merci !");
    }, e.submitter);
  };
}

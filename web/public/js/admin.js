// Tableau de bord administrateur : indicateurs, dossiers à reprendre, catalogue, messages.

const CATALOGUE = {
  hotels: { titre: "Hôtels", chemin: "hotel/hotels", nom: "nom", prix: "prixNuit", stock: "chambresDisponibles" },
  voitures: { titre: "Voitures", chemin: "voiture/voitures", nom: "modele", prix: "prixJour", stock: "vehiculesDisponibles" }
};

async function pageAdmin(racine, _, params) {
  if (!Session.estAdmin) { location.hash = "#/compte"; return; }
  const type = CATALOGUE[params.get("type")] ? params.get("type") : "hotels";
  const c = CATALOGUE[type];
  const [voyages, articles, messages] = await Promise.all(
      [api("GET", "voyage/voyages"), api("GET", c.chemin), api("GET", "notification/messages")]);
  const de = (s) => voyages.filter((v) => v.statut === s);
  const attente = de("TRAITEMENT_MANUEL");
  racine.innerHTML = html`${bandeau("Tableau de bord", "Suivi des dossiers et gestion du catalogue")}
    <div class="conteneur"><section class="bloc quatre indicateurs">
      ${[["Voyages", voyages.length], ["Confirmés", de("CONFIRME").length], ["Annulés", de("ANNULE").length],
         ["Chiffre d'affaires", tnd(de("CONFIRME").reduce((s, v) => s + v.montantTotal, 0))]].map(
          ([t, v]) => html`<div class="panneau"><span class="discret">${t}</span><b>${v}</b></div>`)}
    </section>
    <section class="bloc"><h2>Dossiers en traitement manuel</h2><div class="panneau tableau">
      ${attente.length ? html`<table><tr><th>Référence</th><th>Client</th><th>Motif</th><th></th></tr>
        ${attente.map((v) => html`<tr><td><a href="#/voyage/${v.id}"><b>${v.reference}</b></a></td><td>${v.clientEmail}</td><td>${v.motif}</td>
          <td><button class="btn orange petit" data-reprise="${v.id}">Reprendre</button></td></tr>`)}</table>`
        : html`<p class="discret">Aucun dossier en attente.</p>`}
    </div></section>
    <section class="bloc"><h2>Catalogue</h2>
      <div class="puces">${Object.entries(CATALOGUE).map(([k, x]) => html`<a class="puce ${k === type ? "actif" : ""}" href="#/admin?type=${k}">${x.titre}</a>`)}</div>
      <div class="deux">
        <div class="panneau tableau"><table><tr><th>Nom</th><th>Ville</th><th>Prix</th><th>Stock</th><th></th></tr>
          ${articles.map((a) => html`<tr><td>${a[c.nom]}${a.panneConfirmation ? " (démo : panne)" : ""}</td><td>${a.ville}</td><td>${tnd(a[c.prix])}</td><td>${a[c.stock]}</td>
            <td class="actions"><button class="btn contour petit" data-modifier="${a.id}">Modifier</button>
            <button class="btn danger petit" data-supprimer="${a.id}">Supprimer</button></td></tr>`)}</table></div>
        <form id="article" class="panneau collant"><h3 id="titreForm">Ajouter</h3>
          <input type="hidden" name="id">
          <label>${c.nom === "nom" ? "Nom" : "Modèle"} <input name="nom" required></label>
          <label>Ville <input name="ville" required></label>
          <div class="ligne"><label>Prix (TND) <input name="prix" type="number" min="1" step="any" required></label>
            <label>Stock <input name="stock" type="number" min="0" required></label></div>
          <button class="btn orange large">Enregistrer</button><button type="reset" class="btn contour large">Vider</button>
        </form>
      </div></section>
    <section class="bloc"><h2>Messages reçus</h2>
      ${messages.length ? messages.map((m) => html`<div class="panneau" style="margin-bottom:14px">
        <b>${m.sujet || "(sans sujet)"}</b> <span class="discret">${m.nom} · ${m.email} · ${dateFr(m.dateEnvoi)}</span><p>${m.message}</p>
        <div class="actions">${m.traite ? html`<span class="statut CONFIRME">Traité</span>` : html`<button class="btn petit" data-traite="${m.id}">Marquer traité</button>`}
        <button class="btn danger petit" data-effacer="${m.id}">Supprimer</button></div></div>`)
        : html`<div class="panneau discret">Aucun message.</div>`}
    </section></div>`;

  const agir = (attribut, action) => $$(`[data-${attribut}]`, racine).forEach((b) =>
      b.onclick = () => essayer(async () => { await action(Number(b.dataset[attribut]), b); }, b));
  agir("reprise", async (id) => { const r = await api("PUT", `voyage/voyages/${id}/reprise`); toast("Dossier repris : " + r.statut); await router(); });
  agir("traite", async (id) => { await api("PUT", "notification/messages/" + id); await router(); });
  agir("effacer", async (id) => { if (confirm("Supprimer ce message ?")) { await api("DELETE", "notification/messages/" + id); await router(); } });
  agir("supprimer", async (id) => { if (confirm("Supprimer cet élément ?")) { await api("DELETE", `${c.chemin}/${id}`); toast("Supprimé"); await router(); } });
  const f = $("#article");
  const champ = (nom) => f.elements.namedItem(nom);
  let enCours = null;
  agir("modifier", async (id) => {
    enCours = articles.find((a) => a.id === id);
    champ("nom").value = enCours[c.nom];
    champ("ville").value = enCours.ville;
    champ("prix").value = enCours[c.prix];
    champ("stock").value = enCours[c.stock];
    $("#titreForm").textContent = "Modifier « " + enCours[c.nom] + " »";
    f.scrollIntoView({ block: "nearest" });
  });
  f.onreset = () => { enCours = null; $("#titreForm").textContent = "Ajouter"; };
  f.onsubmit = (e) => {
    e.preventDefault();
    const corps = { [c.nom]: champ("nom").value, ville: champ("ville").value, [c.prix]: Number(champ("prix").value),
      [c.stock]: Number(champ("stock").value), panneConfirmation: enCours?.panneConfirmation || false };
    essayer(async () => {
      await (enCours ? api("PUT", `${c.chemin}/${enCours.id}`, corps) : api("POST", c.chemin, corps));
      toast("Enregistré");
      await router();
    }, e.submitter);
  };
}

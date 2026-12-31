# Agence de voyages en ligne (vol + hôtel + voiture)

Projet SOA et Services Web, 3ème année LI. Un client réserve en une seule demande un vol, un hôtel et une
voiture. Des services SOAP « hérités » (vol, paiement, facturation) cohabitent avec des microservices REST,
et une saga orchestrée garantit la cohérence.

## 1. Installation et lancement

Prérequis : Docker Desktop démarré. Java et Maven ne sont pas nécessaires avec Docker.

```powershell
docker compose up -d --build --wait
```

```powershell
docker compose run --rm newman
```

```powershell
docker compose down -v
```

La première commande compile (Maven dans Docker) et lance les 8 services et RabbitMQ. La deuxième exécute
la collection de tests avec Newman. La troisième arrête tout **et efface les bases** (retour aux données de
démonstration ; sans `-v` les données sont conservées).

### Sans Docker (développement)

Java 17 et Maven 3.8+, plus un RabbitMQ sur `localhost:5672`
(`docker compose up -d rabbitmq`). Compiler avec `mvn clean package`, puis lancer chaque service depuis la
racine du projet, un terminal par service :

```powershell
java -cp "client-service/target/client-service-1.0.jar;client-service/target/lib/*" tn.agence.client.ClientApplication
```

Même forme pour les autres : `tn.agence.vol.VolApplication`, `tn.agence.hotel.HotelApplication`,
`tn.agence.voiture.VoitureApplication`, `tn.agence.paiement.PaiementApplication`,
`tn.agence.facturation.FacturationApplication`, `tn.agence.voyage.VoyageApplication`,
`tn.agence.notification.NotificationApplication`. Sous Linux/macOS remplacer `;` par `:`.
Les bases H2 sont créées dans `./data/`. Lancés tous ensemble, les services mettent environ 40 s à être prêts.

### Interface web

Une fois la pile lancée, ouvrir **http://localhost:8080** (site « VoyaTN », agence fictive).

| Page | Contenu |
|---|---|
| Accueil | recherche rapide, offres à la une, étapes de réservation |
| Destinations | filtres par ville et budget, tri, favoris |
| Détail d'une offre | carrousel, choix de l'hôtel et de la voiture, prix en direct |
| Simulateur | budget par voyageur, répartition par poste |
| Réservation | choix de la carte de test et **suivi en direct des étapes de la saga** |
| Mes voyages | filtres par statut, journal, facture imprimable, e-mail envoyé, annulation |
| Favoris, Profil | favoris gardés dans le navigateur ; modifier ou supprimer son compte |
| Contact & FAQ | formulaire enregistré par notification-service |
| Admin | indicateurs, dossiers à reprendre, gestion des hôtels et voitures, messages reçus |

HTML/CSS/JavaScript sans framework (`web/public/`), responsive, servi par nginx qui transmet `/api/...` aux
services (`web/nginx.conf`, qui interdit les routes `/reservations` au navigateur). Les illustrations sont des
dessins SVG. La police Poppins vient de Google Fonts : sans Internet, la police système est utilisée.

Une « offre » de l'interface est un vol accompagné des hôtels et voitures de la ville d'arrivée ; le prix
« dès » est calculé pour 1 personne et 3 nuits. Les articles de démonstration (complet, panne) n'y figurent
pas : ils restent proposés sur la page de réservation.

## 2. Services et URL

| Service | Type | URL | Base H2 |
|---|---|---|---|
| web (nginx) | interface web | http://localhost:8080 | aucune |
| client-service | REST | http://localhost:8081 | client |
| vol-service | SOAP (hérité) | http://localhost:8082/vol?wsdl | vol |
| hotel-service | REST | http://localhost:8083 | hotel |
| voiture-service | REST | http://localhost:8084 | voiture |
| paiement-service | SOAP (hérité) | http://localhost:8085/paiement?wsdl | paiement |
| facturation-service | SOAP | http://localhost:8086/facturation?wsdl | facturation |
| voyage-service | REST (orchestrateur) | http://localhost:8087 | voyage |
| notification-service | consommateur d'événements | http://localhost:8088/notifications | notification |
| RabbitMQ | console (guest / guest) | http://localhost:15672 | |

Les WSDL figés sont dans le dossier [`wsdl/`](wsdl) ; voyage-service génère ses clients SOAP à partir d'eux.

### Routes REST

| Service | Méthode et chemin | Accès |
|---|---|---|
| client | `POST /clients`, `POST /auth/login` | public |
| | `GET`, `PUT`, `DELETE /clients/{id}` | soi-même ou admin |
| | `GET /clients` | admin |
| hotel / voiture | `GET /hotels?ville=`, `GET /hotels/{id}` (idem `/voitures`) | public |
| | `POST /hotels`, `PUT`, `DELETE /hotels/{id}` | admin |
| | `POST /reservations`, `GET /reservations/{ref}`, `PUT /reservations/{ref}/confirmation`, `DELETE /reservations/{ref}` | interne (saga) |
| voyage | `GET /offres/vols?depart=&destination=` | public |
| | `POST /voyages`, `GET /voyages`, `GET /voyages/{id}`, `GET /voyages/{id}/facture`, `DELETE /voyages/{id}` | connecté |
| | `PUT /voyages/{id}/reprise` | admin |
| notification | `GET /notifications?reference=` | public (démonstration) |
| | `POST /contact` | public |
| | `GET /messages`, `PUT /messages/{id}` (traité), `DELETE /messages/{id}` | admin |
| tous les REST | `GET /diagnostic/sante`, `GET /diagnostic/erreur` (provoque un 500) | public |

Codes : 200, 201, 400 (données invalides), 401 (jeton), 403 (droits), 404, 409 (conflit), 500, 503 (service
SOAP injoignable en lecture). Les erreurs ont la forme `{"code": 404, "erreur": "..."}`.

`POST /voyages` répond **201** dès que le voyage est créé, même si la saga l'annule : le champ `statut`
(`CONFIRME`, `ANNULE`, `TRAITEMENT_MANUEL`), `motif` et `journal` donnent le résultat.

### Opérations SOAP

| Service | Opérations | Fautes |
|---|---|---|
| vol | rechercherVols, reserverVol, confirmerReservation, annulerReservation | VolFault |
| paiement | autoriserPaiement, annulerPaiement, consulterStatut | CarteInvalideFault, FondsInsuffisantFault |
| facturation | genererFacture, consulterFacture | FactureFault |

## 3. Exemples (PowerShell)

```powershell
$token = (Invoke-RestMethod -Method Post http://localhost:8081/auth/login -ContentType application/json -Body '{"email":"sami@demo.tn","motDePasse":"secret123"}').token
```

```powershell
Invoke-RestMethod -Method Post http://localhost:8087/voyages -ContentType application/json -Headers @{Authorization="Bearer $token"; "Idempotency-Key"="voyage-1"} -Body '{"volId":1,"hotelId":1,"voitureId":1,"nombreNuits":3,"passagers":1,"numeroCarte":"4111111111111111"}' | ConvertTo-Json
```

```powershell
Invoke-RestMethod http://localhost:8087/voyages -Headers @{Authorization="Bearer $token"} | ConvertTo-Json -Depth 4
```

Appel SOAP (avec curl) :

```powershell
curl.exe -s -X POST http://localhost:8082/vol -H "Content-Type: text/xml" -d '<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" xmlns:v=\"http://agence.tn/vol\"><s:Body><v:rechercherVols><destination>Paris</destination></v:rechercherVols></s:Body></s:Envelope>'
```

## 4. Données de démonstration

| Compte | Mot de passe | Particularité |
|---|---|---|
| admin@agence.tn | admin123 | rôle ADMIN |
| sami@demo.tn | secret123 | client normal |
| facture.retry@demo.tn | secret123 | la facturation échoue 1 fois |
| facture.panne@demo.tn | secret123 | la facturation échoue 2 fois |

| id | Vol | Hôtel | Voiture |
|---|---|---|---|
| 1 | TU712 Tunis-Paris, 450 | Hotel Lumiere (Paris), 120/nuit | Renault Clio, 40/jour |
| 2 | TU856 Tunis-Istanbul, 600 | Bosphore Palace, 90 | Fiat Egea, 35 |
| 3 | TU000, **complet** | Hotel Complet, **0 chambre** | Peugeot Complet, **0 véhicule** |
| 4 | TU999, **confirmation en panne** | Hotel Panne, **idem** | Citroen Panne, **idem** |

Le catalogue contient aussi des offres pour Rome, Madrid, Dubai, Barcelone et un second hôtel et une seconde voiture
à Istanbul (vols 5 à 8, hôtels et voitures 5 à 9).

## 5. Provoquer chaque échec

| Échec | Comment | Résultat attendu |
|---|---|---|
| Réservation vol / hôtel / voiture | `volId`, `hotelId` ou `voitureId` = 3 | ANNULE, étapes précédentes annulées |
| Confirmation | un des ids = 4 | paiement annulé, réservations annulées, ANNULE |
| Fonds insuffisants | carte `4000000000000002` | FondsInsuffisantFault, ANNULE |
| Carte invalide | carte `4000000000000069` | CarteInvalideFault, ANNULE |
| Timeout, débit effectué | carte `4000000000000119` | consulterStatut = AUTORISE, CONFIRME |
| Timeout au 1er essai seulement | carte `4000000000000135` | 2e essai réussi, CONFIRME |
| Banque muette | carte `4000000000000127` | TRAITEMENT_MANUEL ; la reprise annule |
| Compensation impossible | carte `4000000000000143` + `hotelId` 4 | TRAITEMENT_MANUEL ; la reprise annule |
| Facturation, panne passagère | se connecter avec facture.retry@ | CONFIRME au 2e essai |
| Facturation en panne | se connecter avec facture.panne@ | TRAITEMENT_MANUEL ; la reprise confirme |
| Service arrêté | `docker compose stop facturation-service` (ou un autre) | TRAITEMENT_MANUEL, reprise après `docker compose start` |
| RabbitMQ arrêté | `docker compose stop rabbitmq` | voyage CONFIRME, événement republié au redémarrage |

Carte valide normale : `4111111111111111`.

## 6. Tests avec Postman

Importer `postman/agence-voyage.postman_collection.json` et lancer **toute la collection dans l'ordre**
(Collection Runner) : les requêtes partagent des variables (jetons, identifiants). Elle contient les cas de
succès et d'échec, avec des assertions sur les codes, le statut et le journal de la saga.

## 7. Choix techniques

- **Serveurs embarqués** : Jersey sur Grizzly (REST), `Endpoint.publish` de JAX-WS RI (SOAP). Pas de serveur
  d'applications, pas de Spring : chaque service est un `main()`.
- **Couches** : `model` / `service` / `resource` (classes `*RestRouter`) ; `ws` pour la couche SOAP.
- **Module `commun`** : code technique partagé (JPA, erreurs, JWT). Aucune classe métier n'est partagée.
- **SOAP** : les WSDL ont été produits une fois par les services puis figés dans `wsdl/` ; voyage-service
  utilise `wsimport`, sans dépendre du code des serveurs.
- **Saga orchestrée** et synchrone dans voyage-service ; état et journal enregistrés après chaque étape.
- **Idempotence** : réservations, paiement et facture indexés par la référence du voyage ;
  `Idempotency-Key` sur `POST /voyages` ; une notification par référence.
- **Annulation d'une référence inconnue** mémorisée : une réservation ou autorisation tardive est refusée.
- **Concurrence** : verrou pessimiste sur le stock.
- **Délais** : paiement 4 s (`PAIEMENT_TIMEOUT_MS`), autres SOAP et REST 10 s. La banque simulée bloque 8 s.
- **Événements** : échange `agence.evenements`, file durable, accusé après traitement, republication toutes
  les 10 s si RabbitMQ était arrêté.
- **Sécurité** : mots de passe BCrypt, JWT HS256 (2 h), secret dans `JWT_SECRET`.
- **HTTP/1.1** imposé entre services (la tentative HTTP/2 du client Java perdait le corps des requêtes).

## 8. Limites connues

- Les routes `/reservations`, les services SOAP et `/notifications` ne sont pas authentifiés : en production
  ils seraient sur un réseau interne non exposé.
- Si voyage-service s'arrête pendant une saga, le voyage passe en TRAITEMENT_MANUEL au redémarrage ; la
  reprise est déclenchée par un administrateur, pas automatiquement.
- `POST /voyages` est synchrone : en cas de timeout la réponse peut prendre une dizaine de secondes.
- Annuler un voyage confirmé rembourse et libère les réservations mais n'émet pas d'avoir.
- Les compteurs des pannes simulées sont en mémoire : ils repartent de zéro au redémarrage.
- Un seul exemplaire de voyage-service est prévu (verrous en mémoire).
- H2, secret JWT et comptes de démonstration : réservés à la démonstration.

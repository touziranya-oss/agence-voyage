# Préparer la soutenance

## 1. Présenter le projet en une minute
« Une agence de voyages : le client réserve un vol, un hôtel et une voiture en une seule demande. Les vols,
la banque et la facturation sont des services SOAP hérités ; le reste est en REST. Comme chaque service a sa
propre base, il n'y a pas de transaction globale : voyage-service orchestre une saga et annule ce qui a été
fait quand une étape échoue. À la fin, un événement RabbitMQ déclenche l'e-mail de confirmation. »

## 2. Où est quoi

| Dossier | Contenu | Fichiers à connaître |
|---|---|---|
| `web` | interface et passerelle | `public/js/` (`voyages.js` : suivi de la saga), `nginx.conf` |
| `commun` | code technique | `Jpa`, `RestServer`, `Erreurs`, `Jwt`, `AuthFilter`, `Securise` |
| `client-service` | comptes | `ClientService` (BCrypt, JWT), `ClientRestRouter` |
| `hotel-service`, `voiture-service` | REST | `HotelService` (réserver, confirmer, annuler), `HotelRestRouter` |
| `vol-service` | SOAP | `VolWebService` (contrat), `VolService` (métier) |
| `paiement-service` | SOAP | `PaiementService` (banque simulée) |
| `facturation-service` | SOAP | `FacturationService` |
| `voyage-service` | orchestrateur | **`SagaVoyage`**, `VoyageService`, dossier `client/` |
| `notification-service` | événements | `ConsommateurVoyageConfirme` |

Chaque service : `model` (entités JPA), `service` (règles métier et transactions), `resource` (`*RestRouter`,
HTTP) ou `ws` (SOAP). La couche HTTP ne contient pas de règle métier.

## 3. Suivre une demande `POST /voyages`
1. `AuthFilter` vérifie le JWT et fournit l'`Utilisateur`.
2. `VoyageRestRouter.creer` appelle `VoyageService.creer`.
3. `valider` contrôle les champs (sinon 400) ; `enregistrer` gère l'`Idempotency-Key` et crée le voyage.
4. `SagaVoyage.executer` : `reserverTout` → `payer` → `confirmerEtFacturer`.
5. Après chaque étape, `noter` ajoute une ligne au journal et enregistre le voyage.
6. Si CONFIRME, `publierSiConfirme` envoie `VoyageConfirme` à RabbitMQ.

**À lire absolument : `SagaVoyage.java`.** Les trois drapeaux `volReserve`, `hotelReserve`, `voitureReserve`
et `paiementEngage` disent ce qu'il faut compenser.

## 4. Démonstration conseillée (5 minutes)
1. `docker compose up -d --wait`, montrer les conteneurs et un WSDL.
2. Sur http://localhost:8080 : connexion, voyage réussi : les étapes s'allument en direct ; ouvrir la facture et l'e-mail.
3. `voitureId: 3` : montrer les compensations.
4. Carte `4000000000000119` : timeout puis `consulterStatut`.
5. Se connecter avec `facture.panne@demo.tn` : TRAITEMENT_MANUEL, puis reprise par l'admin depuis le tableau de bord.

## 5. Questions probables et réponses

### Architecture
**Pourquoi des microservices ?** Chaque domaine évolue, se déploie et tombe en panne séparément. Le prix à
payer : les appels réseau et la cohérence à gérer nous-mêmes.

**Pourquoi une base par service ?** Pour le découplage : un service ne dépend pas du schéma d'un autre. On
échange des données uniquement par les API.

**Pourquoi SOAP et REST ensemble ?** Le sujet simule des systèmes hérités dont le contrat ne change plus.
On ne les réécrit pas : l'orchestrateur les consomme à partir de leur WSDL.

**Différence SOAP / REST ?** SOAP est un protocole à messages XML avec contrat WSDL et fautes typées ; REST
est un style basé sur les ressources, les méthodes et les codes HTTP, ici en JSON.

**Qu'est-ce qu'un WSDL ?** La description XML du service : opérations, messages, types (XSD), adresse.
`wsimport` en génère les classes clientes.

### Interface web
**À quoi sert nginx ?** Il sert la page et transmet `/api/<service>/...` au bon service. Le navigateur ne
voit qu'une adresse : pas de CORS à configurer.

**La page contient-elle des règles métier ?** Non. Elle appelle les mêmes API REST que Postman ; la saga et
les contrôles restent dans les services.

**Où est le jeton ?** Dans `sessionStorage`, envoyé dans l'en-tête `Authorization`. Il disparaît à la
fermeture de l'onglet.

### REST
**GET, POST, PUT, DELETE ?** Lire, créer ou lancer une action, remplacer ou faire avancer un état,
supprimer ou annuler. GET, PUT et DELETE sont idempotents ; POST ne l'est pas, d'où `Idempotency-Key`.

**400, 401, 403, 404, 409, 500 ?** Données invalides ; non authentifié ; authentifié mais interdit ;
ressource absente ; conflit avec l'état actuel ; erreur du serveur.

**Pourquoi 201 pour un voyage annulé ?** La ressource « voyage » a bien été créée et reste consultable avec
son historique. Le résultat métier est dans `statut`.

**Comment les exceptions deviennent-elles du JSON ?** Par des `ExceptionMapper` (`Erreurs`) enregistrés dans
`RestServer`.

### Persistance
**Rôle de `persistence.xml` ?** Il déclare l'unité de persistance : fournisseur Hibernate, entités, URL H2.

**Qu'est-ce qu'une transaction ici ?** `Jpa.transaction` fait begin, commit, et rollback si une exception
sort. Elle ne couvre qu'une base.

**Comment éviter de vendre deux fois la dernière chambre ?** `PESSIMISTIC_WRITE` verrouille la ligne de
l'hôtel jusqu'au commit.

### Sécurité
**Comment est stocké le mot de passe ?** Empreinte BCrypt, lente et salée. Elle n'est pas réversible et
n'apparaît jamais en JSON (`@JsonIgnore`).

**Qu'est-ce qu'un JWT ?** Un jeton signé contenant l'id, l'e-mail, le rôle et l'expiration. Les services
vérifient la signature avec le secret partagé, sans appeler client-service. Il est signé, pas chiffré.

**Limite ?** Un compte supprimé garde un jeton valide jusqu'à son expiration (2 h).

### Saga
**Pourquoi pas une transaction distribuée (2PC) ?** Les services SOAP et REST ne la proposent pas, et elle
bloquerait les ressources. La saga enchaîne des transactions locales et compense.

**Orchestration ou chorégraphie ?** Orchestration : un service dirige. Le flux est lisible à un seul endroit.
La chorégraphie (chacun réagit aux événements) est plus découplée mais plus difficile à suivre.

**Réserver puis confirmer, pourquoi ?** La réservation bloque la place ; la confirmation n'arrive qu'après le
paiement. Une annulation avant confirmation ne coûte rien.

**Que faire si le paiement ne répond pas ?** On ne sait pas s'il a été fait. On appelle `consulterStatut` ;
AUTORISE : on continue ; INCONNU : un second essai ; toujours inconnu : TRAITEMENT_MANUEL.

**Le second essai peut-il débiter deux fois ?** Non : le paiement est indexé par la référence du voyage.

**Et si la compensation échoue ?** Trois essais, les autres compensations continuent, puis TRAITEMENT_MANUEL.

**Pourquoi ne pas tout annuler si la facture échoue ?** Le client a payé et ses réservations sont confirmées.
La facture peut être refaite plus tard (`PUT /voyages/{id}/reprise`).

**Que veut dire idempotent ?** Répéter l'opération donne le même résultat qu'une fois.

**Pourquoi mémoriser l'annulation d'une référence inconnue ?** La demande de réservation peut arriver après
l'annulation (réseau lent). Elle sera alors refusée.

**Et si voyage-service tombe au milieu ?** L'état est enregistré à chaque étape. Au redémarrage le voyage
passe en TRAITEMENT_MANUEL et la reprise termine ou annule.

### Événements
**Pourquoi RabbitMQ pour la notification ?** Le client n'a pas à attendre l'e-mail, et une panne de
notification ne doit pas annuler un voyage.

**Échange, file, clé de routage ?** On publie sur l'échange `agence.evenements` avec la clé
`voyage.confirme` ; la liaison envoie le message dans la file `notification.voyage-confirme`.

**Peut-on perdre un message ?** File durable, message persistant, confirmation à la publication, accusé après
traitement, republication si RabbitMQ était arrêté. Il peut arriver deux fois : le consommateur est
idempotent.

### Déploiement et tests
**Que fait le Dockerfile ?** Une étape Maven compile tout, puis chaque image ne garde que le JRE, le jar et
ses dépendances.

**Comment les services se trouvent-ils ?** Par leur nom sur le réseau Docker (`http://hotel-service:8083`),
passé en variables d'environnement.

**Que vérifient les tests ?** Les codes HTTP, le contenu JSON, les fautes SOAP, le statut final et le journal
de chaque scénario d'échec, et que le stock est rendu.

**Qu'amélioreriez-vous ?** Reprise automatique, authentification entre services, saga asynchrone (202 puis
suivi), outbox complète, avoir à l'annulation, API Gateway.

## 6. Avant le jour J
Chaque membre doit pouvoir expliquer `SagaVoyage`, un `RestRouter`, un service SOAP et `persistence.xml`,
et avoir lancé lui-même la démonstration au moins une fois.

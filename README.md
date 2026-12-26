# DÉPARTEMENT MATHÉMATIQUES ET INFORMATIQUE

## « Ingénierie Informatique : Big Data et Cloud Computing »

### II-BDCC 3

### Systèmes Distribués et DevOps

---

# Introduction générale

Dans le cadre de notre formation en troisième année du cycle ingénieur en Big Data et Cloud Computing à l'ENSET Mohammedia, et sous l'encadrement du professeur Mohamed YOUSSFI, nous avons réalisé un projet complémentaire portant sur l'évolution de l'application bancaire E-Bank.

Ce projet consiste à mettre en place un parcours sécurisé de gestion des demandes de crédit, permettant aux clients de soumettre leurs demandes à travers deux canaux : une application web développée avec Angular et un chatbot Telegram intégré à l'aide du protocole MCP (Model Context Protocol).

La solution repose sur une architecture distribuée basée sur les microservices Spring Boot. Elle intègre plusieurs technologies complémentaires, notamment Keycloak pour l'authentification et la gestion des autorisations, Apache Kafka pour la communication événementielle et Spring Boot pour le développement des services métier.

Le système permet également aux conseillers bancaires de consulter, accepter ou refuser les demandes de crédit, tout en assurant le suivi des décisions et l'envoi automatique de notifications aux clients.

Enfin, une extension basée sur un service d'audit permet de conserver l'historique des opérations afin d'améliorer la traçabilité et le suivi des demandes.

Ce rapport présente les différentes étapes de conception, de développement, d'intégration et de validation de cette solution, ainsi que les technologies utilisées et les résultats obtenus.

---

# 1. Architecture globale et présentation du système

## 1.1. Présentation de l'architecture globale

![Architecture globale de l'application E-Bank](images/architecture-globale.png)

L'architecture de l'application E-Bank repose sur une approche microservices, permettant de répartir les responsabilités entre plusieurs services indépendants.

Elle comprend deux interfaces principales : Angular, destinée aux clients et aux conseillers, et un chatbot Telegram intégré via MCP pour le dépôt des demandes de crédit.

La sécurité et le routage des échanges sont assurés respectivement par Keycloak, à travers OpenID Connect et les JWT, et par l'API Gateway.

Eureka assure la découverte des différents microservices, notamment le Customer Service, l'E-Bank Service et le Credit Service, qui centralise la gestion des demandes de crédit.

Par ailleurs, Apache Kafka assure la communication événementielle à travers deux topics :

- `credit.request.created`
- `credit.request.decided`

Le Notification Service consomme les événements de décision afin d'enregistrer les notifications destinées aux clients, tandis que l'Audit Service, utilisé comme extension, conserve l'historique des dépôts et des décisions pour permettre leur consultation par les conseillers.

Cette architecture garantit ainsi une séparation des responsabilités, une communication structurée entre les composants et un suivi centralisé des demandes de crédit.

## 1.2. Présentation des composants et microservices

Le système E-Bank repose sur plusieurs composants indépendants, chacun assurant une responsabilité précise. Le tableau suivant présente les principaux services, leurs ports d'exécution et leurs rôles dans l'application.

| Service | Port | Rôle |
|---|---:|---|
| `discovery-service` (Eureka) | 8761 | Registre des services |
| `gateway-service` | 9999 | Point d'entrée unique |
| `customer-service` | 8056 | Gestion des clients (existant) |
| `ebank-service` | 8057 | Gestion des comptes bancaires (existant) |
| `credit-service` | 8058 | Demandes, décisions, statistiques, lien Telegram et serveur MCP |
| `notification-service` | 8059 | Consommation des décisions et création des notifications |
| `audit-service` | 8060 | Consommateur Kafka indépendant |
| `ebank-bot` | 8088 | Bot Telegram et client MCP vers credit-service |
| Keycloak | 8180 | OpenID Connect et gestion des rôles |
| Kafka | 9092 | Topics `credit.request.created` et `credit.request.decided` |
| Angular | 4200 | Interface client et conseiller |

## 1.3. Parcours de dépôt d'une demande de crédit

![Diagramme du parcours de dépôt d'une demande de crédit](images/parcours-depot-credit.png)

Le système E-Bank propose deux canaux pour le dépôt d'une demande de crédit : l'interface Angular et le chatbot Telegram.

Depuis Angular, le client soumet sa demande à travers une requête HTTP sécurisée par un JWT.

Depuis Telegram, le bot collecte le montant et la durée souhaités, présente un récapitulatif au client et attend sa confirmation avant d'utiliser l'outil MCP `submitCreditRequest`.

Dans les deux cas, les demandes sont transmises au même microservice `credit-service`, qui applique une validation commune, enregistre les informations dans sa base de données et génère une référence unique avec le statut initial `PENDING`.

L'identité du client est récupérée à partir du jeton d'authentification et non du corps de la requête.

Après l'enregistrement, des événements sont publiés dans Apache Kafka, notamment `credit.request.created` lors de la création et `credit.request.decided` après la décision du conseiller.

Le Notification Service consomme les événements de décision afin d'enregistrer les notifications destinées au client et de mettre à jour son espace Angular.

Enfin, Keycloak assure l'authentification et la gestion des rôles, tandis qu'un tableau de bord permet au conseiller de suivre les demandes et leurs statistiques.

---

<<<<<<< HEAD
=======
### D. Spring Cloud Gateway & Routage Dynamique (Port 9999)
La passerelle d'API sert de point d'entrée unique pour toutes les requêtes clients, assurant le routage dynamique vers les microservices sous-jacents enregistrés dans Eureka en utilisant leurs noms en majuscules.

* **Routage Gateway vers Customer-Service (`http://localhost:9999/CUSTOMER-SERVICE/customers`)** :
  ![Test Gateway Customers](images/img11.png)

* **Routage Gateway vers EBank-Service (`http://localhost:9999/EBANK-SERVICE/accounts`)** :
  ![Test Gateway Accounts](./images/img12.png)

* **Routage Gateway vers un compte spécifique (`http://localhost:9999/EBANK-SERVICE/accounts/{id}`)** :
    * *Cas normal (Service client joignable)*:
      ![Compte avec client valide](./images/img13.png)
    * *Cas de tolérance aux pannes (Fallback Resilience4J)* :
      Lorsque le `Customer-Service` est injoignable, le Circuit Breaker se déclenche et renvoie gracieusement `"Not available"` au lieu de lever une erreur critique 500.
      ![Fallback Resilience4J](./images/img14.png)

---

## 4. Conclusion
Cette première étape a permis de valider la mise en place d'une architecture microservices robuste avec Spring Boot et Spring Cloud. La communication inter-services via OpenFeign, la centralisation du routage par la Gateway et la tolérance aux pannes avec Resilience4J sont pleinement fonctionnelles.

____
## 5. Partie 2 : Implémentation de l'Agent IA, MCP et Bots Multi-Plateformes

### A. Tests Initiaux et Limite du Stateless (Sans Mémoire)
1. **Interrogation générale :** Test initial du chatbot en interrogeant l'agent sur une question ouverte (ex: *"C'est quoi Marrakech"* via l'API REST) pour valider le bon fonctionnement du modèle de langage et des réponses textuelles.

   ![Test initial Marrakech](./images/img15.png)

2. **Constat de l'absence de mémoire :** Par défaut, un LLM est *stateless* (sans état) et ne conserve aucun historique des requêtes précédentes. Si l'on envoie un message de salutation (`"Bonjour"`), puis que l'on se présente (`"Bonjour je m'appelle Wissal"`), et qu'ensuite on demande *"c'est quoi mon nom"*, l'agent se montre incapable de s'en souvenir.

   ![ Test Bonjour](./images/img16.png)
   ![Bonjour je m'appelle Wissal](./images/img17.png)
   ![Test sans mémoire (Nom oublié)](./images/img18.png)

---

### B. Ajout de la Mémoire Contextuelle (`ChatMemory`)
Pour contourner la nature *stateless* du LLM, nous avons intégré un mécanisme de gestion de la mémoire conversationnelle (`ChatMemory`) au sein de l'agent IA.
- **Validation de la mémoire :** Après l'intégration de `ChatMemory`, l'agent retient le contexte de la conversation. Lorsque l'on réitère la question *"c'est quoi mon nom"*, l'agent s'en rappelle et répond avec succès : *"Votre nom est Wissal"*.

  ![Test avec ChatMemory (Nom retrouvé)](./images/img19.png)

---

### C. Connexion via le Model Context Protocol (MCP)
Le protocole **MCP** est mis en œuvre pour connecter l'agent intelligent du bot (`ebank-bot` sur le port `8058`) aux micro-services métiers (`customer-service` et `ebank-service`), permettant à l'IA d'interagir dynamiquement avec les données bancaires et clients de l'application distribuée.

---

### D. Intégration et Tests des Clients Multi-Plateformes (Telegram et Discord)

1. **Client Telegram (`@eb_wissal_bot`) :**
    - Configuration et génération du token sécurisé via **BotFather**.
    - Le bot relaie les interactions en temps réel avec l'agent IA tout en gérant les indicateurs d'action de frappe (`ActionType.TYPING`).

   ![Création du bot sur Telegram via BotFather](./images/img20.png)

2. **Client Discord (`ebank-app`) :**
    - Enregistrement de l'application sur le portail développeur Discord et attribution des permissions d'interaction.
    - Ajout et autorisation du bot sur le serveur Discord personnel (*"Serveur de Wissal Biyi"*).

   ![Configuration et autorisation Discord](./images/img21.png)
   ![Ajout au serveur Discord](./images/img22.png)
----
## 7. Conclusion de la Partie 2

Cette seconde partie a permis d'enrichir l'architecture microservices eBanking en y intégrant une couche d'intelligence artificielle générative moderne et performante. Grâce au couplage de **Spring AI** avec le modèle Grok et l'utilisation du protocole **MCP**, le chatbot est désormais capable d'interagir dynamiquement avec les données des différents services métiers.

L'implémentation de la mémoire conversationnelle (**`ChatMemory`**) a résolu la problématique inhérente au caractère *stateless* des LLM, garantissant ainsi un suivi contextuel fluide et personnalisé des échanges avec l'utilisateur. Enfin, le déploiement multi-plateforme à travers l'API REST (Swagger), le bot **Telegram** et l'intégration **Discord** démontre la robustesse, la flexibilité et l'interopérabilité de la solution distribuée mise en place.

---

# Suite : demandes de crédit

## Architecture
```mermaid
flowchart LR
  A[Angular] -->|OIDC| K[Keycloak]
  A -->|JWT| G[Gateway :9999]
  G --> C[credit-service :8060]
  G --> N[notification-service :8059]
  T[Telegram] --> B[ebank-bot]
  B -->|client credentials| K
  B -->|MCP + JWT rôle BOT| C
  C --> DC[(credit-db)]
  C -->|outbox, clé = référence| Q[[Kafka credit-events]]
  Q --> N
  N --> DN[(notification-db)]
```

## Lancement
1. `cd infra && docker compose up -d` (Kafka 9092, Keycloak 8080).
2. Démarrer discovery-service puis gateway-service, credit-service, notification-service (`./mvnw spring-boot:run`), ainsi que les services existants.
3. Bot : définir `TELEGRAM_TOKEN`, `DISCORD_TOKEN`, `XAI_API_KEY` ; adapter `getBotUsername()` ; lancer ebank-bot.
4. `cd angular-front && npm install && npm start` puis ouvrir http://localhost:4200.

## Kafka
Broker `localhost:9092`, topic `credit-events` (création automatique), clé = référence, groupe `notification-service`.
Événements : `CREDIT_CREATED`, `CREDIT_DECIDED`. Ils sont enregistrés en base puis publiés (outbox).

## Comptes de démonstration (mot de passe 1234)
`client1`, `client2` (CLIENT), `conseiller1` (CONSEILLER). Les secrets du realm sont réservés à la démonstration.

## Commandes Telegram
`/link CODE`, `/credit`, `/annuler`, `/statut` (extension choisie : suivi des demandes).

## Scénarios à tester
1. client1 dépose une demande dans Angular, puis une autre par Telegram : les deux apparaissent chez conseiller1.
2. Arrêter Telegram avant `OUI` (ou répondre `NON`) : aucune demande créée.
3. Arrêter notification-service, traiter la demande Telegram, redémarrer : la notification arrive.
4. Rejouer le même événement : aucun doublon. Commande :
   `docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic credit-events --from-beginning`
   puis recoller la ligne de décision dans `kafka-console-producer.sh --topic credit-events`.
5. client2 : `GET http://localhost:9999/CREDIT-SERVICE/api/requests/{référence}` renvoie 403. client1 sur `/api/advisor/stats` ou sur la décision : 403.
   Jeton : client `ebank-test`, grant `password`, sur http://localhost:8080/realms/ebank/protocol/openid-connect/token

## Captures d'écran
À ajouter après exécution : dépôt Angular, conversation Telegram, tableau de bord, notification.
>>>>>>> f4882e321abec7c17b8a171444ddeeeadb5cf15a

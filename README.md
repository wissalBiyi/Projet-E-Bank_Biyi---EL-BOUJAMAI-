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


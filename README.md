# AniTracker


## Pile technique

| Couche | Choix |
|---|---|
| Serveur | Java 11 + Servlets natifs (Tomcat 9) |
| Persistance | En mémoire (`ConcurrentHashMap`) — pas de base de données |
| JSON | Gson 2.10.1 |
| Client | HTML / CSS / JavaScript natifs |
| API externe | [Jikan v4](https://jikan.moe/) (MyAnimeList, sans clé) |

## Démarrage rapide (Docker)

Prérequis : Docker. 

```bash
docker compose up -d --build
```

Puis ouvrir **http://localhost:8080/AniTracker/** dans un navigateur.

Pour arrêter :

```bash
docker compose down
```

## Documents de conception

| TME | Sujet | Fichier |
|---|---|---|
| TME6 | Dossier global du projet | `usercase_tme6.pdf` |
| TME7 | Conception du serveur (Servlets, API REST) | `design_tme7.pdf` |
| TME8 | Conception du client (SPA, écrans, AJAX) | `design_tme8.pdf` |



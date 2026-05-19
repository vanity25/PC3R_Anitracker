# AniTracker
ShuoLiang YANG - 21500629

Feiyang CHU - 21208393
## Pile technique

| Couche      | Choix                                                          |
| ----------- | -------------------------------------------------------------- |
| Serveur     | Java 11 + Servlets natifs (Tomcat 9)                           |
| Persistance | En mémoire (`ConcurrentHashMap`) — pas de base de données |
| JSON        | Gson 2.10.1                                                    |
| Client      | HTML / CSS / JavaScript natifs                                 |
| API externe | [Jikan v4](https://jikan.moe/) (MyAnimeList, sans clé)           |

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

## Démarrage avec Eclipse

Prérequis :

- **Eclipse IDE for Enterprise Java and Web Developers** (la version Java standard n'inclut pas le support Tomcat)
- **JDK 11** (le `.classpath` est figé sur `JavaSE-11`)
- **Apache Tomcat 9.0.x** décompressé localement (⚠️ pas Tomcat 10+, qui utilise `jakarta.*` au lieu de `javax.servlet.*`)

### 1. Enregistrer le runtime Tomcat 9 dans Eclipse

`Window → Preferences → Server → Runtime Environments → Add...`

- Choisir **Apache → Apache Tomcat v9.0**
- Indiquer le dossier d'installation de Tomcat 9
- JRE : JDK 11

### 2. Importer le projet

`File → Import → General → Existing Projects into Workspace`

- *Select root directory* : le dossier `AniTracker/` de ce dépôt
- **Décocher** *Copy projects into workspace* 
- Finish

### 3. Associer le runtime au projet

Si le projet affiche l'erreur *« Target runtime Apache Tomcat v9.0 is not defined »* :

- Clic droit sur le projet → `Properties → Targeted Runtimes`
- Cocher **Apache Tomcat v9.0** → Apply and Close
- Puis `Project → Clean...` pour reconstruire

### 4. Lancer l'application

Clic droit sur le projet → `Run As → Run on Server` → choisir Tomcat v9.0 → Finish.

L'application est accessible sur **http://localhost:8080/AniTracker/**.

## Documents de conception

| TME  | Sujet                                      | Fichier               |
| ---- | ------------------------------------------ | --------------------- |
| TME6 | Dossier global du projet                   | `usercase_tme6.pdf` |
| TME7 | Conception du serveur (Servlets, API REST) | `design_tme7.pdf`   |
| TME8 | Conception du client (SPA, écrans, AJAX)  | `design_tme8.pdf`   |

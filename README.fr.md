# Albums

[English](README.md) | **Français**

[![CI](https://github.com/FlashMacKing/LbcTestTechniqueAndroid/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/FlashMacKing/LbcTestTechniqueAndroid/actions/workflows/ci.yml)

Une application Android native pour parcourir 100 albums et leurs 5 000 morceaux, y faire des recherches et garder ses favoris, **en ligne ou hors ligne**. C'est ma réponse au [test technique Android de leboncoin](docs/ASSIGNMENT.md).

| Albums | Un album | Détail d'un morceau | Recherche |
|---|---|---|---|
| <img src="docs/screenshots/albums.png" width="200" alt="Grille de pochettes sous deux onglets et un champ de recherche"> | <img src="docs/screenshots/album.png" width="200" alt="Les morceaux d'un album, chacun avec un cœur"> | <img src="docs/screenshots/details.png" width="200" alt="Grande image, titre et numéros d'un morceau, avec d'autres morceaux de son album"> | <img src="docs/screenshots/search.png" width="200" alt="Morceaux dont le titre contient les deux mots saisis"> |

**En bref**

- **Kotlin, Jetpack Compose et Spark**, le design system de leboncoin
- **Sept modules**, avec les couches de la Clean Architecture et MVVM
- **Hors ligne d'abord :** Room alimente les écrans, et le réseau ne fait que le mettre à jour
- **Accessible :** pensée pour les lecteurs d'écran, les grands textes et les gestes imprécis, et testée avec TalkBack
- **Plus de 150 tests** qui ne demandent aucun appareil, et au moins 85 % de couverture de la logique, vérifiés à chaque pull request
- **Un pipeline de skills et d'agents IA**, où une personne valide chaque design, chaque plan et chaque fusion

L'application et les autres documents sont en anglais.

## Sommaire

1. [Lancer l'application](#lancer-lapplication)
2. [Parcours utilisateur](#parcours-utilisateur)
3. [Accessibilité](#accessibilité)
4. [Architecture](#architecture)
5. [Données](#données)
6. [Images avec Coil](#images-avec-coil)
7. [Injection de dépendances avec Hilt](#injection-de-dépendances-avec-hilt)
8. [Qualité](#qualité)
9. [Release et production](#release-et-production)
10. [Pipeline de skills et d'agents](#pipeline-de-skills-et-dagents)
11. [Les choix et leur coût](#les-choix-et-leur-coût)
12. [Problèmes trouvés et corrigés](#problèmes-trouvés-et-corrigés)
13. [Évolutions prévues](#évolutions-prévues)
14. [Autres documents](#autres-documents)

## Lancer l'application

Il faut le JDK 17 et le SDK Android 36. L'application fonctionne à partir d'Android 7.0 (API 24).

Ouvrez le projet dans Android Studio et lancez `app`, ou utilisez la ligne de commande :

```bash
# Installer sur un appareil connecté ou un émulateur
./gradlew :app:installDebug

# Compiler, lancer tous les tests unitaires et lint, et vérifier la couverture
./gradlew :app:assembleDebug testDebugUnitTest :domain:test lintDebug :koverVerifyLogic

# Facultatif, une fois par clone : lancer les tests unitaires avant chaque commit
git config core.hooksPath .githooks
```

## Parcours utilisateur

```mermaid
graph LR
    open(["Ouvrir l'application"]) --> albums["Onglet Albums<br/>100 pochettes"]
    albums -->|toucher une pochette| album["Un album<br/>50 morceaux"]
    albums -->|saisir des mots| results["Résultats"]
    albums <-->|changer d'onglet| favourites["Onglet Favoris"]
    album -->|toucher un morceau| details["Détail du morceau"]
    results -->|toucher un morceau| details
    favourites -->|toucher un morceau| details
    details -->|toucher un autre morceau| details
    details -->|See all| album
```

| L'utilisateur veut | Ce que fait l'application |
|---|---|
| **Parcourir** | Affiche 100 pochettes, plus rapides à parcourir que 5 000 lignes |
| **Trouver un morceau** | Filtre tous les titres à chaque lettre, dans n'importe quel ordre de mots, même hors ligne |
| **Garder un morceau** | Un cœur sur chaque morceau l'ajoute à l'onglet Favoris |
| **Corriger une erreur** | Propose d'annuler quand un morceau est retiré depuis l'onglet Favoris |
| **Voir les derniers albums** | Met à jour au démarrage, en tirant vers le bas, et au retour si la dernière vérification date d'une heure. Il n'y a pas de bouton d'actualisation |
| **S'en servir sans réseau** | Affiche les albums enregistrés, avec un message et un bouton pour réessayer |
| **Revenir plus tard** | Retrouve l'écran, l'onglet, la recherche et la position, même si Android a fermé l'application |

| Annuler | Hors ligne, albums enregistrés | Hors ligne, rien d'enregistré | Grand texte |
|---|---|---|---|
| <img src="docs/screenshots/undo.png" width="200" alt="Favoris vides avec un message qui propose d'annuler"> | <img src="docs/screenshots/update-failed.png" width="200" alt="Albums enregistrés avec un message : la mise à jour a échoué"> | <img src="docs/screenshots/nothing-saved.png" width="200" alt="Message d'erreur avec un bouton pour réessayer"> | <img src="docs/screenshots/large-text.png" width="200" alt="Résultats de recherche avec un texte à 200 %"> |

La grille a deux, trois ou cinq colonnes, selon la largeur de la fenêtre :

| Paysage | Tablette |
|---|---|
| <img src="docs/screenshots/landscape.png" width="430" alt="Cinq colonnes d'albums en paysage"> | <img src="docs/screenshots/tablet.png" width="200" alt="Trois colonnes d'albums sur une tablette"> |

## Accessibilité

Une application n'est terminée que si les personnes en situation de handicap peuvent aussi s'en servir. Voici ce qui a été fait pour elles, et testé avec **TalkBack**, le lecteur d'écran d'Android.

| Pour les personnes qui | Ce que fait l'application |
|---|---|
| **Sont aveugles** | Lit un album comme un seul bouton, « Album #1, 50 tracks », et chaque cœur avec le titre de son morceau et son état. Les images décoratives sont ignorées |
| **Ne voient pas un changement à l'écran** | Annonce le chargement, le nombre de résultats, une mise à jour échouée, une page vide ou introuvable, et une image qui n'a pas pu être chargée |
| **Ne peuvent pas tirer l'écran vers le bas** | Donne aux lecteurs d'écran une action « Refresh albums ». Pour tout le monde, l'application se met aussi à jour seule, au démarrage et au retour après une heure |
| **Ont besoin d'un grand texte** | Affiche les titres en entier, même à 200 % sur un téléphone étroit. La mise en page s'agrandit au lieu de couper |
| **Ont du mal à viser, ou des tremblements** | Donne au moins 48 dp à chaque cible, n'ouvre et ne retire jamais un second élément après un double appui accidentel, et permet d'annuler pendant 10 secondes dans l'onglet Favoris |
| **Distinguent mal les couleurs** | N'utilise jamais la couleur seule : un favori est un cœur plein, les autres sont en contour |
| **Préfèrent des mots simples** | Dit ce qui s'est passé et quoi faire ensuite, avec un seul bouton clair |

Des tests automatiques vérifient les libellés, les annonces, la taille des onglets, les doubles appuis et les titres entiers en grand texte. Une mise à jour ne peut donc pas les casser sans que cela se voie.

**Limites connues :** l'heure, sur la barre d'état orange, est moins contrastée que conseillé pour un petit texte (3,5:1 au lieu de 4,5:1), et l'application n'existe qu'en anglais pour l'instant.

## Architecture

Une flèche signifie « dépend de ». Le compilateur fait respecter ces frontières : un écran ne peut pas appeler le réseau, même par erreur.

```mermaid
graph TD
    app[":app<br/>démarrage, navigation, analytics"]
    subgraph Presentation["Présentation"]
        albums[":feature:albums<br/>albums, recherche, favoris"]
        album[":feature:album<br/>un album"]
        detail[":feature:detail<br/>un morceau"]
        ui[":core:ui<br/>composables partagés"]
    end
    subgraph Domain["Domaine"]
        domain[":domain<br/>modèles et contrats, Kotlin pur"]
    end
    subgraph Data["Données"]
        data[":data<br/>réseau, base, repositories"]
    end

    app --> albums & album & detail
    app --> data
    app --> domain
    albums & album & detail --> ui
    albums & album & detail --> domain
    data --> domain
```

Dans une fonctionnalité, l'état descend et les événements remontent :

```mermaid
graph LR
    db[("Room")] -->|Flow| repo["Repository"] -->|Flow| vm["ViewModel"] -->|"StateFlow de UiState"| screen["Écran"]
    screen -->|"appui, recherche, mise à jour"| vm
    vm -->|"enregistrer, mettre à jour"| repo
    repo --> db
```

- **Le ViewModel** survit à la rotation, donc rien n'est téléchargé à nouveau.
- **La route** reçoit le ViewModel. **L'écran** reçoit de simples valeurs et des callbacks, ce qui simplifie les aperçus et les tests.
- **Il n'y a pas de use cases,** car ils ne feraient que transmettre un appel à un repository.

[docs/architecture.md](docs/architecture.md) résume l'architecture, les patterns et les bibliothèques.

## Données

### D'où elles viennent

Le flux est un fichier JSON unique de 5 000 éléments. Chacun a un `albumId`, et ils forment 100 albums de 50 : l'application appelle donc un élément un **morceau** (`Track`). Un morceau a trois formes, et un changement du flux ou de la base reste à l'intérieur de `:data` :

```mermaid
graph LR
    feed["Flux JSON"] -->|"Retrofit et<br/>Kotlin Serialization"| dto["TrackDto<br/>interne à :data"]
    dto --> entity["TrackEntity<br/>interne à :data"]
    entity --> track["Track<br/>:domain"]
```

### Comment elles sont enregistrées avec Room

```mermaid
erDiagram
    albums {
        int id PK
        int albumId
        string title
        string imageUrl
        string thumbnailUrl
    }
    favorites {
        int id PK "id d'un morceau"
    }
    feed_version {
        int id PK "toujours 0"
        string etag
    }
```

- **`albums` contient les morceaux.** La table garde le nom de la première version, pour que les données enregistrées restent valides. Les 100 albums viennent d'une requête qui regroupe les morceaux, donc rien n'est stocké deux fois.
- **`favorites` est à part, sans clé étrangère :** une mise à jour qui remplace tous les morceaux ne peut pas effacer un favori.
- **`feed_version` contient l'`ETag`** du flux enregistré, sur une seule ligne.
- **Les migrations sont automatiques et testées.** Les [schémas](data/schemas) sont dans le dépôt.

### Comment elles sont mises à jour

```mermaid
graph TD
    ask["Demander le flux, avec l'ETag enregistré"] --> answer{"Réponse"}
    answer -->|"304, inchangé"| same["Garder les albums<br/>Rien n'est téléchargé ni écrit"]
    answer -->|"200, nouveau flux"| replace["Remplacer les morceaux et l'ETag<br/>en une seule transaction"]
    answer -->|"Hors ligne, erreur<br/>ou flux vide"| keep["Garder les albums enregistrés<br/>Afficher un message et réessayer"]
```

Une erreur peut venir du serveur ou d'un JSON invalide. Grâce à la transaction, l'utilisateur ne voit jamais une moitié de mise à jour. Un flux vide n'est accepté que si rien n'est enregistré, car une erreur du serveur est plus probable que la fin de tous les albums. Un morceau illisible est laissé de côté, et les autres sont enregistrés.

Si la base elle-même est illisible, l'application affiche une erreur au lieu de planter, et réessaie jusqu'à ce que la lecture fonctionne.

## Images avec Coil

- **Un seul chargeur d'images pour toute l'application,** créé dans [`AlbumsApplication`](app/src/main/java/fr/leboncoin/androidrecruitmenttestapp/AlbumsApplication.kt) : une image chargée sur un écran est réutilisée sur le suivant.
- **Deux caches,** en mémoire et sur disque. Les images déjà vues peuvent s'afficher hors ligne.
- **Deux tailles :** les listes chargent la miniature, et seul le détail charge la grande image.
- **Une place fixe pour chaque image,** avec une icône en attendant, donc rien ne bouge sous le doigt.
- **Un en-tête `User-Agent`** sur chaque demande d'image, qui donne le nom de l'application au serveur.

## Injection de dépendances avec Hilt

| Module Hilt | Fournit |
|---|---|
| [`NetworkModule`](data/src/main/java/fr/leboncoin/data/di/NetworkModule.kt) | Le lecteur JSON, OkHttp, Retrofit et le service du flux |
| [`DatabaseModule`](data/src/main/java/fr/leboncoin/data/di/DatabaseModule.kt) | La base Room et ses deux DAO |
| [`RepositoryModule`](data/src/main/java/fr/leboncoin/data/di/RepositoryModule.kt) | Le vrai repository derrière chaque contrat de `:domain` |

Chaque ViewModel demande un contrat et ne voit jamais l'implémentation. La base, le client réseau et les repositories n'existent qu'une fois dans l'application. Les singletons ne gardent que le contexte de l'application, donc ils ne peuvent pas provoquer de fuite d'activité. Les tests de navigation remplacent `RepositoryModule` par des fakes et utilisent la vraie activité.

## Qualité

Tous les tests tournent sur la JVM, sans appareil ni réseau.

| Partie | Comment elle est testée |
|---|---|
| Repositories et ViewModels | De petits fakes, pour chaque état, échec, nouvel essai et annulation |
| Base de données | Une vraie base Room, avec ses migrations et un fichier impossible à ouvrir |
| Écrans | Du vrai code Compose avec Robolectric, y compris les doubles appuis et la mise en page de chaque largeur |
| Navigation | La vraie activité, y compris quand Android la recrée |
| Réseau | L'adresse du flux, les en-têtes et la lecture, avec une réponse préparée |

```mermaid
graph LR
    commit["Commit<br/>tests unitaires, hook local"] --> pr["Pull request"]
    pr --> lint["Lint"]
    pr --> test["Tests unitaires<br/>couverture de la logique ≥ 85 %"]
    lint & test --> build["Compilation<br/>debug et release"]
    build --> merge["Je relis et je fusionne"]
```

La couverture compte `:domain`, `:data` et les ViewModels. Elle laisse de côté l'interface Compose, la configuration Hilt et le code généré, où un pourcentage dit peu de choses sur la qualité.

**Performances**

- Au retour dans l'application, le flux n'est demandé que si la dernière vérification date d'une heure.
- Un flux inchangé coûte une petite requête, sans téléchargement ni écriture.
- Le premier écran lit 100 albums. Les 5 000 morceaux ne sont lus que pendant une recherche, hors du thread principal.
- Les listes ne construisent que ce qui est visible, avec des clés stables.
- Un appui sur un cœur, dans un album ou dans les résultats, relit les identifiants des favoris, pas les morceaux.

## Release et production

### Configuration

| Réglage | Valeur |
|---|---|
| Identifiant de l'application | `fr.leboncoin.androidrecruitmenttestapp` |
| Version | `1.0`, code `1` |
| Versions d'Android | API 24 à 36 |
| Outils de compilation | Kotlin 2.2.10, Android Gradle plugin 8.10.1, JDK 17 |
| Versions des bibliothèques | Toutes dans [`libs.versions.toml`](gradle/libs.versions.toml) |

| | Debug | Release |
|---|---|---|
| Logs réseau | Une ligne par requête | Aucun |
| LeakCanary | Inclus | Absent |
| Permissions | Internet, et celles de LeakCanary | Internet seulement |
| Réduite avec R8 | Non | Oui, 2,7 Mo au lieu de 16,3 Mo |
| Logs de debug | Gardés | Supprimés |
| Signature | Clé de debug | Votre clé, ou aucune |

### Créer une release signée

La clé reste en dehors du dépôt. Ajoutez ces lignes dans `~/.gradle/gradle.properties`, avec un chemin complet et des barres obliques `/` :

```properties
releaseKeystore=C:/keys/albums.jks
releaseKeystorePassword=...
releaseKeyAlias=...
releaseKeyPassword=...
```

En CI, utilisez des variables comme `ORG_GRADLE_PROJECT_releaseKeystore`. Ensuite :

```bash
# Pour un téléphone
./gradlew :app:assembleRelease

# Pour un store
./gradlew :app:bundleRelease
```

Sans ces propriétés, la release se compile quand même, mais elle n'est pas signée et ne peut pas être installée.

À chaque version publiée, augmentez `versionCode` et gardez `app/build/outputs/mapping/release/mapping.txt`. Sans ce fichier, un rapport de plantage de l'application réduite est illisible.

### Liste de contrôle pour la production

Ce tableau résume toute la préparation de la release. **À venir** signifie que ce n'est pas encore construit, et la [roadmap](docs/roadmap.md) dit quand et pourquoi.

| Sujet | Ce qu'il faut en production | État |
|---|---|---|
| **Stabilité** | Aucun plantage hors ligne, avec un flux cassé ou vide, ou une base illisible | Fait |
| **Données cassées** | Un morceau illisible ne bloque pas la mise à jour des autres | Fait |
| **Données** | Des migrations qui gardent les albums enregistrés et les favoris | Fait |
| **Vie privée** | Une seule permission, aucun service de suivi, aucun secret dans le dépôt | Fait |
| **Sécurité** | Des adresses HTTPS pour le flux et ses images, et les données venant d'autres applications sont ignorées au démarrage | Fait |
| **Contrôles** | Lint, tests et couverture avant chaque fusion | Fait |
| **Signature** | Une clé lue en dehors du dépôt | Fait. La clé finale appartient à l'éditeur |
| **Taille** | Réduction avec R8, et aucune ressource inutile | Fait |
| **Release en CI** | Compiler la version release à chaque pull request | Fait |
| **Identité** | Un vrai nom et une vraie icône | Fait |
| **Accessibilité** | Utilisable avec TalkBack et avec un grand texte | Fait |
| **Sauvegarde** | Des favoris qui suivent l'utilisateur sur un nouveau téléphone | Fait |
| **Rapports de plantage** | Un service qui signale à l'équipe les plantages et les écrans lents | À venir |
| **Vrai téléphone** | La version release utilisée sur un vrai téléphone | Fait |
| **Anciens téléphones** | Testée sur Android 7 (API 24), la plus ancienne version acceptée | Fait |
| **Analytics** | Un vrai service à la place du log | À venir |

L'application réduite a été testée sur l'émulateur avec une clé de test : parcours principal, rotation, arrêt du processus, redémarrage hors ligne, sauvegarde et restauration, et 3 000 actions aléatoires, sans plantage.

## Pipeline de skills et d'agents

J'utilise Claude Code comme assistant, avec une méthode écrite dans le dépôt. [CLAUDE.md](CLAUDE.md) contient les règles du projet, et [`.claude/`](.claude) contient les skills et les agents.

```mermaid
graph TD
    subgraph decide["1. Décider"]
        direction LR
        design["design-screen"] --> ok1{"Je valide<br/>le design"} --> plan["plan-feature"] --> ok2{"Je valide<br/>le plan"}
    end
    subgraph create["2. Construire"]
        direction LR
        slice["feature-slice<br/>nouvelle fonctionnalité"] ~~~ fix["fix-bug<br/>d'abord un test qui échoue"]
    end
    subgraph check["3. Vérifier"]
        direction LR
        verify["verify-android<br/>build, tests, lint, couverture"] --> reviewer[["android-reviewer<br/>lit le code"]] --> tester[["device-tester<br/>utilise l'application"]]
    end
    subgraph deliver["4. Livrer"]
        direction LR
        pr{"Je relis et je fusionne<br/>la pull request"} --> checker[["production-checker<br/>teste la release"]]
    end
    idea(["Idée"]) --> decide --> create --> check --> deliver
    bug(["Bug"]) --> create
```

Les rectangles sont des skills, les doubles bordures des agents, et les losanges mes décisions. Un problème trouvé à l'étape 3 ou 4 revient à l'étape 2.

**Un skill est une méthode** que l'assistant suit :

| Skill | Rôle |
|---|---|
| [`design-screen`](.claude/skills/design-screen/SKILL.md) | Concevoir ou évaluer un écran avec Spark et une liste de contrôle UX |
| [`plan-feature`](.claude/skills/plan-feature/SKILL.md) | Comparer les options, puis lister les changements et les tests |
| [`feature-slice`](.claude/skills/feature-slice/SKILL.md) | Construire du domaine aux données puis à l'interface, avec des tests à chaque étape |
| [`fix-bug`](.claude/skills/fix-bug/SKILL.md) | Reproduire, prouver avec un test qui échoue, corriger la cause |
| [`verify-android`](.claude/skills/verify-android/SKILL.md) | Lancer tous les contrôles et donner les vrais résultats |
| [`write-docs`](.claude/skills/write-docs/SKILL.md) | Noter les décisions, et vérifier chaque phrase dans le code |
| [`submission-check`](.claude/skills/submission-check/SKILL.md) | Comparer le dépôt avec chaque exigence |

**Un agent est un contrôle indépendant.** Il commence sans connaître le raisonnement de l'auteur, et n'a pas le droit de modifier le projet :

| Agent | Rôle |
|---|---|
| [`android-reviewer`](.claude/agents/android-reviewer.md) | Cherche les bugs, les fuites, le code lent et les règles de modules non respectées |
| [`device-tester`](.claude/agents/device-tester.md) | Tourne, redémarre et déconnecte l'application sur un émulateur |
| [`production-checker`](.claude/agents/production-checker.md) | Juge la version release avant une remise ou une publication |

Tous les changements ne passent pas par toutes les étapes. Un document n'en demande aucune, et un bug ne demande pas de design. Le dernier contrôle a été utile : il a trouvé trois bugs que les tests et les relectures précédentes avaient manqués.

## Les choix et leur coût

| Choix | Raison | Coût |
|---|---|---|
| Sept modules | Le compilateur fait respecter les frontières, et chaque partie se teste seule | Plus de fichiers de build que n'en demande une petite application |
| MVVM avec `StateFlow` | Le ViewModel survit à la rotation, et l'interface a toujours une valeur à jour | Chaque écran a besoin d'un état explicite |
| Navigation Compose | Une seule activité, et Android retrouve l'écran ouvert | Une bibliothèque de plus |
| Hilt | Remplace des conteneurs écrits à la main, avec des erreurs trouvées à la compilation | Le code généré allonge la compilation |
| Room comme source de vérité | Les albums restent disponibles hors ligne, avec un seul chemin des données à l'écran | Un schéma de base à maintenir |
| Les favoris dans leur propre table | Une mise à jour ne peut pas les effacer, et un appui ne recharge pas les morceaux | Certains ViewModels combinent deux sources |
| `ETag` enregistré avec les morceaux | Un flux inchangé n'est ni téléchargé ni écrit à nouveau | Il faut l'effacer si l'on change ce qui est enregistré depuis le flux |
| Des modèles séparés pour le réseau, la base et le domaine | Un changement du flux ou du schéma reste dans `:data` | De petits mappers à maintenir |
| Les albums avant les morceaux | 100 pochettes se parcourent plus vite que 5 000 lignes | Un appui de plus pour atteindre un morceau |
| Deux onglets, pas de barre en bas | Il n'y a que deux destinations, et la recherche va avec les albums | À revoir avec une troisième destination |
| Recherche en mémoire | Les résultats suivent chaque lettre, hors ligne, sans index | À revoir avec une recherche en base si le flux grandit beaucoup |
| Pas de pagination | Le flux n'a pas de pages, et aucune liste n'en a besoin | À revoir si le flux grandit beaucoup |
| Retrofit, Kotlin Serialization et Coil | Déjà dans le projet, faits pour Kotlin et les coroutines | Aucun de plus |
| Spark | Le design system déjà utilisé par le projet | Ses composants limitent la personnalisation |

## Problèmes trouvés et corrigés

Dans le projet d'origine :

| Problème | Correction |
|---|---|
| La compilation échouait, car les bibliothèques demandent le SDK 36 | Compiler avec le SDK 36 |
| L'adresse du flux menait à un hôte qui n'existe plus | Utiliser l'adresse de l'énoncé |
| Le test du ViewModel ne compilait pas | Réécrit avec un faux repository et un dispatcher de test |
| Le chargement tournait dans `GlobalScope` | Utilise `viewModelScope` |
| La liste était perdue et téléchargée à nouveau à chaque rotation | Chargée une fois et gardée dans un `StateFlow` |
| Un singleton gardait une référence vers une activité | Garde le contexte de l'application |
| Les logs réseau complets étaient actifs en release et absents en debug | Des logs simples, en debug seulement |
| La carte d'album réutilisait son `modifier` sur l'image | L'image a son propre `Modifier` |
| Un téléchargement échoué montrait un écran vide | Un état d'erreur pour réessayer, ou les albums enregistrés avec un message |
| Toucher le numéro d'un album ou d'un morceau ne faisait rien | Les numéros sont des étiquettes, donc toute la carte ouvrait le détail. Aujourd'hui, un album ouvre ses morceaux |
| L'heure et la batterie étaient en blanc sur blanc quand le téléphone était en mode sombre | Barre d'état orange avec des icônes blanches |
| Le contenu pouvait passer sous l'encoche de la caméra en paysage | L'écran respecte l'encoche |
| L'écran de détail ajoutait une seconde icône au lanceur, et d'autres applications pouvaient l'ouvrir | Ce n'est plus une activité à part |
| L'écran de détail ne recevait jamais l'album choisi | L'identifiant de l'album fait partie de la route |

Dans mes propres premières versions, trouvés par les derniers contrôles :

| Problème | Correction |
|---|---|
| Une réponse vide du serveur effaçait tous les albums enregistrés | Elle compte comme une mise à jour échouée |
| Une base impossible à ouvrir faisait planter l'application à chaque démarrage | Affiche l'erreur, et réessaie jusqu'à ce que la lecture fonctionne |
| Un double appui sur certains boutons ouvrait aussi un album | Le premier écran ignore le second appui |
| Un seul morceau sans titre bloquait la mise à jour de tous les autres | Il est laissé de côté, et les autres sont enregistrés |

## Évolutions prévues

Les prochaines versions sont pensées autour de ce que l'utilisateur pourra faire. Rien de ceci n'est encore construit.

```mermaid
graph LR
    now(["Aujourd'hui, 1.0<br/>Parcourir, chercher,<br/>garder ses favoris"]) --> v1["1.1<br/>Tout le monde<br/>peut s'en servir"]
    v1 --> v2["1.2<br/>Les favoris sont<br/>faciles à gérer"]
    v2 --> v3["1.3<br/>Il y a une raison<br/>de revenir"]
    v3 --> v4["2.0<br/>Elle marche sur<br/>tous mes appareils"]
```

| Version | Nouveau pour l'utilisateur | Pourquoi à ce moment |
|---|---|---|
| **1.1 Pour tous** | L'application en français, avec des plantages signalés à l'équipe | Corriger d'abord ce qui exclut des personnes |
| **1.2 Mes favoris** | Trier, chercher et partager ses favoris, et garder un album entier | Beaucoup de valeur pour peu de travail, car les favoris existent déjà |
| **1.3 Découvrir** | Un badge « Nouveau », une notification facultative, les morceaux vus récemment, et un geste pour passer d'un morceau à l'autre | Donne une raison de revenir |
| **2.0 Partout** | Les mêmes favoris sur tous les appareils, une mise en page pour tablette, et des liens qui ouvrent l'application | Demande un compte et un serveur, donc vient en dernier |

**La [roadmap complète](docs/roadmap.md)** (en anglais) compare aujourd'hui avec chaque version, et donne l'effort, le risque principal, comment savoir si c'est réussi, et ce qui est écarté volontairement.

## Autres documents

- [Architecture, patterns et bibliothèques](docs/architecture.md)
- [Roadmap](docs/roadmap.md) : les quatre prochaines versions, fonctionnalité par fonctionnalité
- [Décisions d'architecture](docs/adr) : Room, pas de pagination, une seule activité, favoris et `ETag`
- [Design](docs/design.md) : mise en page, états, interactions et accessibilité
- [Toutes les captures d'écran](docs/screenshots)
- [L'énoncé](docs/ASSIGNMENT.md)

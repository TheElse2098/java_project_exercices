# java_project_exercices

Exercices du projet *Robotic Factory* (cours SLR, Télécom Paris) : 

## Contenu du dépôt

| Dossier | Rôle | Port |
| ------- | ---- | ---- |
| `fr.tp.inf112.projects.robotsim` | le simulateur (modèle, interface `CanvasViewer`, serveur de persistance `WebServer`) | 80 (`WebServer`) |
| `fr.tp.slr201.projects.robotsim.service.simulation` | le microservice de simulation (exercices 3 et 4) | 8080 |
| `microservice` | le « Hello World » Spring Boot de l'exercice 3 (`/hello`, `/greeting`) | 8081 |
| `server_exercises` | les exercices sur les serveurs (`connected_jvms`) | — |

Versions utilisées : Java 21, Spring Boot 3.5.6, Jackson 2.19.2, JUnit 5.12.2, Kafka 3.9.1 (broker et `kafka-clients`).

## Guide pour le projet

Le projet est développé avec l'IDE *IntelliJ IDEA*, alors que les PDF des exercices sont écrits pour Eclipse. Les trois projets sont des projets Maven : chaque IDE les ouvre donc sans configuration propre à l'IDE, et seule la manière de les importer et de les lancer change.

Le simulateur `robotsim` n'est pas un projet Maven à l'origine. Son `pom.xml` garde le code dans `src` (`<sourceDirectory>src</sourceDirectory>`), récupère `jgrapht-core` sur Maven Central et référence les deux bibliothèques du cours (`canvas-viewer.jar`, `graph.jar`) directement dans `libs/`. Le microservice de simulation dépend de `robotsim` par ses coordonnées Maven (`fr.tp.inf112:fr.tp.inf112.projects.robotsim:1.0-SNAPSHOT`) : les deux projets doivent donc être ouverts dans le même espace de travail, sinon Maven ne trouve pas `robotsim`.

### Lancement avec IntelliJ IDEA

1. Ouvrir le dossier `fr.tp.inf112.projects.robotsim` comme projet.
2. Dans l'onglet **Maven** (à droite), cliquer sur **+** et choisir `fr.tp.slr201.projects.robotsim.service.simulation/pom.xml` : le service devient un second module de la même fenêtre, et IntelliJ le relie directement au module `robotsim`.
3. Pour l'exercice 4 uniquement, démarrer Kafka dans Ubuntu (WSL), dans deux terminaux :
   ```bash
   cd ~/kafka_2.13-3.9.1
   bin/zookeeper-server-start.sh config/zookeeper.properties
   ```
   ```bash
   cd ~/kafka_2.13-3.9.1
   bin/kafka-server-start.sh config/server.properties
   ```
4. Lancer, dans cet ordre, avec le ▶ dans la marge à côté de chaque classe : `WebServer` (`robotsim/server`), `SimulationApplication` (service), puis `SimulatorApplication` (`robotsim/app`).
5. Dans la fenêtre du simulateur, ouvrir `test.factory` par le menu d'ouverture, puis démarrer l'animation.

> Conseil : `WebServer` enregistre les usines dans son répertoire de travail. Si aucune usine n'est proposée à l'ouverture, il suffit de lancer `SimulatorApplication`, d'enregistrer l'usine sous le nom `test.factory`, puis de la rouvrir : une usine créée par le `main()` n'a pas d'identifiant, et le service en a besoin pour la retrouver.

Le test de sérialisation se lance avec le ▶ à côté de `testSerialization()` dans `test/fr/tp/inf112/projects/robotsim/TestRobotSimSerializationJSON.java`. La même classe contient un `main()` qui ouvre le simulateur classique avec une usine passée par le JSON (aller-retour Factory → JSON → Factory).

### Lancement avec Eclipse (d'après les PDF)

Les PDF des exercices 3 et 4 décrivent la configuration suivante.

1. **Installer les extensions.** Dans **Help → About → Installation Details**, vérifier que les fonctionnalités *M2E* (intégration de Maven) sont installées ; sinon, les ajouter par **Help → Install New Software…** depuis le site de mise à jour de la version d'Eclipse. Installer ensuite *Spring Tools 4* par **Help → Eclipse Marketplace…** (recherche « Spring »), puis redémarrer Eclipse.
2. **Importer les projets.** Le PDF crée le microservice avec l'assistant **File → New → Other → Spring Boot → Spring Starter Project** (type Maven, dépendance *Spring Web*). Comme les projets existent déjà ici, il suffit de les importer par **File → Import → Maven → Existing Maven Projects**, en sélectionnant `fr.tp.inf112.projects.robotsim` et `fr.tp.slr201.projects.robotsim.service.simulation` dans le même espace de travail.
3. **Relier le service au simulateur.** Le PDF ajoute le projet `robotsim` au *Java Build Path* du service, puis les jars de Jackson et `kafka-clients` au simulateur avec **Add External JARs**. Avec les `pom.xml` de ce dépôt, ces étapes sont inutiles : M2E résout la dépendance vers `robotsim` dans l'espace de travail, et Jackson comme `kafka-clients` sont déclarés dans le `pom.xml` de `robotsim`.
4. **Lancer.** Dans le même ordre qu'avec IntelliJ : `WebServer` et `SimulatorApplication` par clic droit → **Run As → Java Application**, le service par clic droit → **Run As → Spring Boot App**. Le bouton carré rouge de la vue *Console* arrête le serveur. Le test se lance par **Run As → JUnit Test**.
5. **Kafka (exercice 4).** Kafka ne fonctionne que sous Linux : le PDF propose WSL ou une machine virtuelle, Java 8 ou plus, et la ligne `listeners=PLAINTEXT://localhost:9092` dans `config/server.properties`. Le PDF utilise ZooKeeper, qui n'existe plus à partir de Kafka 4 : il faut donc une version 3.x (ici 3.9.1).

## Bilan des exercices 3 et 4 : notions retenues et choix d'implémentation

### Exercice 3 : microservices et API REST

Maven : un `pom.xml` donne au projet une identité (`groupId`, `artifactId`, `version`) qu'un autre projet peut demander comme une bibliothèque. `robotsim` devient donc un projet Maven plutôt qu'un *Build Path* manuel, et les 24 jars de `libs/jgrapht/lib` se réduisent à `jgrapht-core`, le seul réellement utilisé. Le service utilise Spring Boot 3.5.6 et non 4.1.1, parce que la version 4 passe à Jackson 3 alors que le PDF repose sur Jackson 2, et Java 21 pour lire les classes de `robotsim`.

Le service expose `/start`, `/factory` et `/stop`, avec une `ConcurrentHashMap` des usines en cours, parce que plusieurs requêtes peuvent arriver en même temps. L'essentiel du travail concerne Jackson, qui écrit un objet par ses getters publics et le relit en remplissant un objet vide. Chaque erreur donne donc une règle : `@JsonIgnore` sur les getters dérivés, `@JsonProperty` sur les vrais attributs sans getter, `@JsonManagedReference`/`@JsonBackReference` entre `Factory` et `Component`, un constructeur vide par classe, et une liste blanche de classes pour le typage polymorphe. Deux pièges montrent les limites d'une correction locale : renommer `heigth` en `height` casse la sérialisation Java du serveur de persistance (hauteurs à 0, graphe vide), et le *path finder* doit être écrit sans son usine pour éviter un cycle.

### Exercice 4 : microservices orientés événements

Avec Kafka, le viewer ne demande plus l'usine 10 fois par seconde : le service la publie à chaque changement. La première difficulté est réseau, car Kafka tourne dans WSL et le service sous Windows ; le mode *mirrored* de WSL partage `localhost` entre les deux. `Factory` délègue ensuite ses notifications à un `FactoryModelChangedNotifier`, local dans le simulateur et Kafka dans le service.

Trois choix s'écartent du PDF : le nom du topic est défini une seule fois dans `robotsim` (le PDF en donne deux différents), le consommateur lit à partir de `latest` avec un groupe unique pour ne pas rejouer les anciennes simulations, et le controller garde son propre indicateur `animationRunning`.

## Utilisation de Claude : des consignes Eclipse à IntelliJ

Les deux PDF décrivent chaque étape avec les menus d'Eclipse. J'ai donc utilisé l'IA pour que lorsqu'une consigne est mentionnée sous Eclipse, il indique l'équivalent dans IntelliJ, ou explique pourquoi l'étape n'a plus lieu d'être (ex. Maven). 

| Consigne Eclipse (PDF) | Équivalent utilisé avec IntelliJ |
| ---------------------- | -------------------------------- |
| installer M2E | inutile : Maven est intégré à IntelliJ (**Add as Maven Project** sur le `pom.xml`) |
| installer Spring Tools 4 | inutile : une application Spring Boot se lance comme une classe Java |
| assistant *Spring Starter Project* | start.spring.io, puis passage à Spring Boot 3.5.6 dans le `pom.xml` |
| **Run As → Spring Boot App** | `>` dans la marge à côté de la classe `…Application` |
| *Java Build Path* → ajouter `robotsim` | dépendance Maven vers `robotsim` + les deux projets dans la même fenêtre |
| **Add External JARs** (Jackson, `kafka-clients`) | dépendances `jackson-databind` et `kafka-clients` dans le `pom.xml` de `robotsim` |
| lancement JUnit | `junit-jupiter` dans le `pom.xml`, dossier `test`, ▶ à côté de la méthode de test |

Pour l'exercice 3, Claude propose le code dans la conversation pour traduire les grosses implémentations Eclipse en IntelliJ, et ce code est saisi puis testé à la main.


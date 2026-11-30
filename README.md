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

Le projet est développé avec *IntelliJ IDEA*, et non Eclipse comme dans les PDF. `robotsim` est converti en projet Maven : le *Java Build Path* et les **Add External JARs** des PDF sont remplacés par des dépendances dans les `pom.xml`, ce qui permet d'ouvrir le projet dans les deux IDE. Le service de simulation dépend de `robotsim`, les deux projets doivent donc être ouverts ensemble.

### Lancement avec IntelliJ IDEA

1. Ouvrir `fr.tp.inf112.projects.robotsim`, puis ajouter `fr.tp.slr201.projects.robotsim.service.simulation/pom.xml` par l'onglet **Maven** $\rightarrow$ **+**.
2. Exercice 4 : démarrer ZooKeeper puis Kafka (version 3.9.1, sous WSL) dans deux terminaux :
   ```bash
   cd ~/kafka_2.13-3.9.1
   bin/zookeeper-server-start.sh config/zookeeper.properties
   ```
   ```bash
   cd ~/kafka_2.13-3.9.1
   bin/kafka-server-start.sh config/server.properties
   ```
3. Lancer dans cet ordre : `WebServer`, `SimulationApplication`, `SimulatorApplication`.
4. Ouvrir `test.factory` dans le simulateur, puis démarrer l'animation. S'il n'existe pas, l'enregistrer d'abord depuis le simulateur.

Le test de sérialisation est `TestRobotSimSerializationJSON` (dossier `test` de `robotsim`).

### Lancement avec Eclipse

Avec M2E et Spring Tools 4 installés comme indiqué dans le PDF de l'exercice 3 :

1. Importer `fr.tp.inf112.projects.robotsim` et `fr.tp.slr201.projects.robotsim.service.simulation` dans le même espace de travail (**File $\rightarrow$ Import $\rightarrow$ Maven $\rightarrow$ Existing Maven Projects**).
2. Lancer dans le même ordre : `WebServer` et `SimulatorApplication` par **Run As $\rightarrow$ Java Application**, `SimulationApplication` par **Run As $\rightarrow$ Spring Boot App**, le test par **Run As $\rightarrow$ JUnit Test**.

Pour Kafka, il faut une version 3.x, car ZooKeeper, utilisé dans le PDF de l'exercice 4, n'existe plus à partir de Kafka 4. Sous WSL, la ligne `listeners=PLAINTEXT://localhost:9092` du PDF ne suffit pas à joindre Kafka depuis Windows : il faut aussi `networkingMode=mirrored` dans `.wslconfig`.

## Bilan des exercices 3 et 4 : notions retenues et choix d'implémentation

### Exercice 3 : microservices et API REST

Le passage de `robotsim` à Maven réduit les 24 jars de `libs/jgrapht/lib` à `jgrapht-core`, le seul réellement utilisé. Le service utilise Spring Boot 3.5.6 plutôt que la version 4.1.1 proposée par start.spring.io, parce que la version 4 passe à Jackson 3 alors que le PDF repose sur Jackson 2, et Java 21 pour lire les classes de `robotsim`.

Le service expose `/start`, `/factory` et `/stop`, avec une `ConcurrentHashMap` des usines en cours. Pour Jackson, chaque erreur a donné une règle appliquée à tout le modèle : `@JsonIgnore` sur les getters dérivés, `@JsonProperty` sur les vrais attributs sans getter, `@JsonManagedReference`/`@JsonBackReference` entre `Factory` et `Component`, un constructeur vide par classe, et une liste blanche complétée par `BasicPoint` et `CopyOnWriteArrayList`. Deux pièges montrent les limites d'une correction locale : renommer `heigth` en `height` casse la sérialisation Java du serveur de persistance (hauteurs à 0, graphe vide), et le *path finder* doit être écrit sans son usine pour éviter un cycle.

### Exercice 4 : microservices orientés événements

`Factory` délègue ses notifications à un `FactoryModelChangedNotifier`, local dans le simulateur et Kafka dans le service, et le viewer consomme les événements au lieu d'interroger `/factory`.

Trois choix s'écartent du PDF : le nom du topic est défini une seule fois dans `robotsim` (le PDF en donne deux différents), le consommateur lit à partir de `latest` avec un groupe unique pour ne pas rejouer les anciennes simulations, et le controller garde son propre indicateur `animationRunning`.

## Utilisation de Claude : des consignes Eclipse à IntelliJ

Les deux PDF décrivent chaque étape avec les menus d'Eclipse. J'ai donc utilisé l'IA pour que lorsqu'une consigne est mentionnée sous Eclipse, il indique l'équivalent dans IntelliJ, ou explique pourquoi l'étape n'a plus lieu d'être (ex. Maven). 

| Consigne Eclipse (PDF) | Équivalent utilisé avec IntelliJ |
| ---------------------- | -------------------------------- |
| installer M2E | inutile : Maven est intégré à IntelliJ (**Add as Maven Project** sur le `pom.xml`) |
| installer Spring Tools 4 | inutile : une application Spring Boot se lance comme une classe Java |
| assistant *Spring Starter Project* | start.spring.io, puis passage à Spring Boot 3.5.6 dans le `pom.xml` |
| **Run As $\rightarrow$ Spring Boot App** | `>` dans la marge à côté de la classe `…Application` |
| *Java Build Path* $\rightarrow$ ajouter `robotsim` | dépendance Maven vers `robotsim` + les deux projets dans la même fenêtre |
| **Add External JARs** (Jackson, `kafka-clients`) | dépendances `jackson-databind` et `kafka-clients` dans le `pom.xml` de `robotsim` |
| lancement JUnit | `junit-jupiter` dans le `pom.xml`, dossier `test`, `>` à côté de la méthode de test |

Pour les exercices 3 et 4, Claude propose le code dans la conversation pour traduire les instructions Eclipse en IntelliJ, et ce code/ces instructions sont saisis puis testés à la main.


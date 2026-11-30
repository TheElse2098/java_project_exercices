# java_project_exercices

Exercises of the *Robotic Factory* project (SLR course, Télécom Paris): 

## Repository content

| Folder | Role | Port |
| ------ | ---- | ---- |
| `fr.tp.inf112.projects.robotsim` | the simulator (model, `CanvasViewer` interface, `WebServer` persistence server) | 80 (`WebServer`) |
| `fr.tp.slr201.projects.robotsim.service.simulation` | the simulation microservice (exercises 3 and 4) | 8080 |
| `microservice` | the Spring Boot "Hello World" of exercise 3 (`/hello`, `/greeting`) | 8081 |
| `server_exercises` | the exercises on servers (`connected_jvms`) | — |

Versions used: Java 21, Spring Boot 3.5.6, Jackson 2.19.2, JUnit 5.12.2, Kafka 3.9.1 (broker and `kafka-clients`).

## Project guide

The project is developed with *IntelliJ IDEA*, and not Eclipse as in the PDFs. `robotsim` is converted into a Maven project: the *Java Build Path* and the **Add External JARs** of the PDFs are replaced by dependencies in the `pom.xml` files, which makes it possible to open the project in both IDEs. The simulation service depends on `robotsim`, so both projects must be opened together.

### Launching with IntelliJ IDEA

1. Open `fr.tp.inf112.projects.robotsim`, then add `fr.tp.slr201.projects.robotsim.service.simulation/pom.xml` through the **Maven** tab $\rightarrow$ **+**.
2. Exercise 4: start ZooKeeper then Kafka (version 3.9.1, under WSL) in two terminals:
   ```bash
   cd ~/kafka_2.13-3.9.1
   bin/zookeeper-server-start.sh config/zookeeper.properties
   ```
   ```bash
   cd ~/kafka_2.13-3.9.1
   bin/kafka-server-start.sh config/server.properties
   ```
3. Launch in this order: `WebServer`, `SimulationApplication`, `SimulatorApplication`.
4. Open `test.factory` in the simulator, then start the animation. If it does not exist, save it first from the simulator.

The serialization test is `TestRobotSimSerializationJSON` (`test` folder of `robotsim`).

### Launching with Eclipse

With M2E and Spring Tools 4 installed as described in the PDF of exercise 3:

1. Import `fr.tp.inf112.projects.robotsim` and `fr.tp.slr201.projects.robotsim.service.simulation` into the same workspace (**File $\rightarrow$ Import $\rightarrow$ Maven $\rightarrow$ Existing Maven Projects**).
2. Launch in the same order: `WebServer` and `SimulatorApplication` with **Run As $\rightarrow$ Java Application**, `SimulationApplication` with **Run As $\rightarrow$ Spring Boot App**, the test with **Run As $\rightarrow$ JUnit Test**.

For Kafka, a 3.x version is required, because ZooKeeper, used in the PDF of exercise 4, no longer exists from Kafka 4 onwards. Under WSL, the `listeners=PLAINTEXT://localhost:9092` line of the PDF is not enough to reach Kafka from Windows: `networkingMode=mirrored` is also needed in `.wslconfig`.

## Review of exercises 3 and 4: lessons learned and implementation choices

### Exercise 3: microservices and REST API

Converting `robotsim` to Maven reduces the 24 jars of `libs/jgrapht/lib` to `jgrapht-core`, the only one actually used. The service uses Spring Boot 3.5.6 rather than version 4.1.1 offered by start.spring.io, because version 4 moves to Jackson 3 whereas the PDF relies on Jackson 2, and Java 21 to read the classes of `robotsim`.

The service exposes `/start`, `/factory` and `/stop`, with a `ConcurrentHashMap` of the factories being simulated. For Jackson, each error gave a rule applied to the whole model: `@JsonIgnore` on derived getters, `@JsonProperty` on real attributes without a getter, `@JsonManagedReference`/`@JsonBackReference` between `Factory` and `Component`, an empty constructor per class, and a whitelist extended with `BasicPoint` and `CopyOnWriteArrayList`. Two pitfalls show the limits of a local fix: renaming `heigth` to `height` breaks the Java serialization of the persistence server (heights at 0, empty graph), and the *path finder* must be written without its factory to avoid a cycle.

### Exercise 4: event-driven microservices

`Factory` delegates its notifications to a `FactoryModelChangedNotifier`, local in the simulator and Kafka in the service, and the viewer consumes the events instead of polling `/factory`.

Three choices depart from the PDF: the topic name is defined only once in `robotsim` (the PDF gives two different ones), the consumer reads from `latest` with a unique group so as not to replay previous simulations, and the controller keeps its own `animationRunning` flag.

## Using Claude: from Eclipse instructions to IntelliJ

Both PDFs describe each step with the Eclipse menus. I therefore used the AI so that, whenever an instruction is given for Eclipse, it indicates the equivalent in IntelliJ, or explains why the step is no longer needed (e.g. Maven). 

| Eclipse instruction (PDF) | Equivalent used with IntelliJ |
| ------------------------- | ----------------------------- |
| install M2E | unnecessary: Maven is built into IntelliJ (**Add as Maven Project** on the `pom.xml`) |
| install Spring Tools 4 | unnecessary: a Spring Boot application runs like a Java class |
| *Spring Starter Project* wizard | start.spring.io, then switch to Spring Boot 3.5.6 in the `pom.xml` |
| **Run As $\rightarrow$ Spring Boot App** | `>` in the gutter next to the `…Application` class |
| *Java Build Path* $\rightarrow$ add `robotsim` | Maven dependency on `robotsim` + both projects in the same window |
| **Add External JARs** (Jackson, `kafka-clients`) | `jackson-databind` and `kafka-clients` dependencies in the `pom.xml` of `robotsim` |
| JUnit launch | `junit-jupiter` in the `pom.xml`, `test` folder, `>` next to the test method |

For exercises 3 and 4, Claude proposes the code in the conversation to translate the Eclipse instructions into IntelliJ, and this code/these instructions are typed in then tested by hand.


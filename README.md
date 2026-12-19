# University Exam Scheduling System

## Project Description

The University Exam Scheduling System is a Java-based desktop application designed to help Student Affairs staff organize university examinations.

The application is developed using Java, JavaFX, and Maven. It is intended to run locally on Windows without requiring an internet connection or an external database server.

## Documentation

The user documentation is on the [project wiki](https://github.com/RegalVortex/CE302---Quiz-Scheduler/wiki):

- [Usage](https://github.com/RegalVortex/CE302---Quiz-Scheduler/wiki/Usage): importing files, setting the exam period, generating a schedule and reading the four views
- [Error Messages](https://github.com/RegalVortex/CE302---Quiz-Scheduler/wiki/Error-Messages): what each message means and what to do

The same help pages are also inside the application (Help → User Guide or F1).

## Technologies

- **Programming Language:** Java 23
- **User Interface:** JavaFX 23.0.2
- **Build Tool:** Apache Maven
- **Testing Framework:** JUnit 5.11.4
- **Data Persistence:** Java Object Serialization (planned)

## Project Structure

```text
src/
├── main/
│   ├── java/com/quizscheduler/
│   │   ├── ui/
│   │   ├── app/
│   │   ├── domain/
│   │   └── data/
│   └── resources/
│       ├── fxml/
│       ├── css/
│       └── help/
└── test/
    └── java/com/quizscheduler/
        ├── domain/
        └── data/
```

## Requirements

To build and run the project, the following are required:

- JDK 23
- Apache Maven
- An IDE such as IntelliJ IDEA (optional)

JavaFX dependencies and JUnit are managed through Maven using the `pom.xml` file.

## Building and Running

### Using IntelliJ IDEA

1. Open the project in IntelliJ IDEA.
2. Make sure the project SDK and Maven Runner use JDK 23.
3. Open the Maven tool window.
4. Under **Lifecycle**, run `clean`.
5. Under **Lifecycle**, run `compile`.
6. Under **Plugins → javafx**, run `javafx:run`.

### Using Command Line

If Maven is installed and configured in the system PATH, open a terminal in the project root directory and execute:

```bash
mvn clean compile
```

To run the application:

```bash
mvn javafx:run
```

To execute the tests:

```bash
mvn test
```

## Testing

JUnit 5 is used for automated testing. Tests are located under `src/test/java`.

The project includes an initial test to verify that the JUnit test environment is configured correctly. Additional tests will cover domain logic and data handling as these components are implemented.

## Application Entry Point

The application starts from:

```text
com.quizscheduler.ui.ExamSchedulerApp
```

The JavaFX application initializes the `ApplicationController` and loads the main window from `MainView.fxml`.

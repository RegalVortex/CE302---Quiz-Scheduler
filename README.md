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

## Building the Windows Installer

The project can be packaged as a standalone Windows installer using `jpackage`.

### Additional Requirements

In addition to the regular build requirements, installer generation requires:

- **JDK 23.0.2** (a full JDK installation, including `jpackage` and `jlink`).
- **WiX Toolset 3.14.1** (required by `jpackage` to generate EXE installers).

Make sure both the JDK `bin` directory and WiX Toolset 3 `bin` directory are included in the system `PATH`.

### 1. Build the Application

Open PowerShell in the project root directory and run:

```powershell
mvn clean package
```

### 2. Prepare the Installer Input

Copy the runtime dependencies:

```powershell
mvn dependency:copy-dependencies -DoutputDirectory=target/installer-input
```

Copy the application JAR:

```powershell
Copy-Item target/se302-quiz-scheduler-1.0.0.jar target/installer-input/
```

Make sure the installer input directory contains the application JAR and all required JavaFX dependencies, including their Windows-specific JAR files.

### 3. Generate the EXE Installer

Run the following command in PowerShell from the project root:

```powershell
jpackage --type exe --name "University Exam Scheduling System" --app-version 1.0.0 --vendor "Izmir University of Economics" --input target\installer-input --main-jar se302-quiz-scheduler-1.0.0.jar --main-class com.quizscheduler.ui.ExamSchedulerApp --java-options '--module-path=$APPDIR --add-modules=javafx.controls,javafx.fxml,javafx.web' --dest target\installer-exe --win-menu --win-shortcut
```

### 4. Installer Output

After successful packaging, the installer is generated at:

```text
target/installer-exe/University Exam Scheduling System-1.0.0.exe
```

The installer bundles the application with its required Java runtime and creates:

- A Windows Start Menu entry.
- A desktop shortcut.

The generated EXE can be distributed through the GitHub Releases page.

**Note:** The installer is intended for 64-bit Windows systems. The first installation may take a few minutes.

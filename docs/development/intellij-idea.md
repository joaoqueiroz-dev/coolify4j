# IntelliJ IDEA setup

## Prerequisites

- IntelliJ IDEA with Java and Maven support enabled.
- JDK 17 or newer. JDK 17 is the preferred baseline; JDK 21 can also build with the configured Java 17 release target.
- Network access for Maven plugin downloads on the first build.

## Open the existing repository

1. Select **Open** on the welcome screen, or **File > Open** in an existing window.
2. Select the repository root or root `pom.xml`. If prompted, open it as a project and import Maven configuration.
3. Trust the project after reviewing its contents.
4. Wait for synchronization and indexing. If needed, right-click the root POM and select **Add as Maven Project**.
5. Confirm the Maven tool window shows parent `coolify4j` and child `coolify4j-sdk`.

The Maven structure already exists. Do not create a second project through an archetype or Spring Initializr.

## Configure Java

1. Open **File > Project Structure > Project** (`Ctrl+Alt+Shift+S` on the default Windows keymap).
2. Select a JDK 17 or newer as the project **SDK**. Use **Add JDK from disk** for an installed JDK or **Download JDK** if needed.
3. Set language level to Java 17. Let the module inherit the project SDK.
4. Keep `maven.compiler.release` set to `17` in the parent POM. Running Maven on JDK 21 does not change the library target.

## Configure Maven

Open **Settings > Build, Execution, Deployment > Build Tools > Maven** (`Ctrl+Alt+S`). Labels may vary by IntelliJ version.

- Select **Bundled Maven** as Maven home, or a local Maven 3.9.x installation.
- Set **JDK for importer** under Maven importing to the project JDK.
- Set **JRE** under Maven runner to the same JDK.
- Reload all Maven projects.

The JDK running IntelliJ does not automatically configure the project SDK, Maven runner, or terminal PATH. The repository does not include a Maven Wrapper yet.

## Apply the shared Java style

Keep **Editor > Code Style > Enable EditorConfig support** enabled. The root `.editorconfig` defines Java indentation, wrapping, braces and explicit-import conventions for sources and tests. Use **Reformat Code** (`Ctrl+Alt+L`) and **Optimize Imports** (`Ctrl+Alt+O`) before submitting a change. See [Java formatting](../../CONTRIBUTING.md#java-formatting) for the project conventions.

For a full style check, IntelliJ's command-line formatter supports `format -d -allowDefaults -r -m "*.java" coolify4j-sdk/src`; run it through the IntelliJ launcher for your installation. The `-d` option validates without changing files. See the [official command-line formatter documentation](https://www.jetbrains.com/help/idea/command-line-formatter.html). It starts a background IDE instance and normally requires the GUI instance to be closed; isolated IDE configuration is an advanced alternative. Maven does not enforce formatting yet.

## Run the first build

In the Maven tool window, select **Execute Maven Goal**, choose the root project, and enter:

```text
clean verify
```

Alternatively, from a terminal with Java and Maven on PATH:

```shell
mvn clean verify
```

Expected result: both reactor projects succeed, configuration and local HTTPS tests pass, and Maven produces `coolify4j-sdk/target/coolify4j-sdk-0.1.0-alpha.3-SNAPSHOT.jar`. No Coolify instance is needed. Tests use the JDK's `keytool` to generate an ephemeral localhost certificate and trust it only in the test client. Keep the `release` profile disabled for ordinary development; see [release preparation](releases.md) for unsigned packaging checks and signing.

This is a library: there is no `main` method, application run configuration, or Spring Boot server to start. Start development by importing and building the Maven reactor.

## Terminal setup on Windows

Bundled Maven works from the IDE's Maven tool window even when `mvn` is unavailable in PowerShell. For builds outside the IDE:

1. Set `JAVA_HOME` to your JDK directory, not its `bin` directory.
2. Add `%JAVA_HOME%\bin` to your user PATH.
3. Install Maven 3.9.x and add its `bin` directory to your user PATH.
4. Open a new terminal and check:

```shell
java -version
mvn -version
```

Confirm Maven reports the intended Java home. Do not commit machine-specific paths or IDE configuration.

## Troubleshooting

- **Invalid target release: 17:** Maven uses an older JDK; correct its runner JDK.
- **Java or Maven not recognized:** configure terminal PATH or use the Maven tool window.
- **SDK module missing:** import the root POM and reload Maven.
- **Plugin resolution failure:** check connectivity, offline mode, and proxy settings. Do not disable TLS validation.

## References

- [IntelliJ Maven support](https://www.jetbrains.com/help/idea/maven-support.html)
- [IntelliJ SDK configuration](https://www.jetbrains.com/help/idea/sdk.html)
- [Maven Java release target](https://maven.apache.org/guides/mini/guide-java-target.html)

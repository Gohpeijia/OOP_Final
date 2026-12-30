scalaVersion := "3.3.5"

lazy val root = rootProject
  .settings(
    name := "Project_25128737",
    libraryDependencies ++= Seq(
      "org.scalafx" %% "scalafx" % "21.0.0-R32",
      "org.scalameta" %% "munit" % "1.0.0" % Test
    ),
    // JavaFX modules for Windows, including the FXML loader
    libraryDependencies ++= Seq("base", "controls", "fxml", "graphics")
      .map(m => ("org.openjfx" % s"javafx-$m" % "21.0.4").classifier("win")),
    scalacOptions ++= Seq("-deprecation", "-feature", "-Wunused:all"),
    fork := true,
    // ai-assisted: #14
    // why: The app and the source checks both need the project root in forked JVMs.
    javaOptions += s"-Dagridiary.project=${baseDirectory.value.getAbsolutePath}",
    // ai-assisted: #17
    // why: Load JavaFX as named modules in app and test runs to address the warning reported in #17.
    javaOptions ++= {
      val converter = fileConverter.value
      val javafxJars = (Compile / dependencyClasspath).value.map(_.data)
        .filter(jar => jar.name.startsWith("javafx-") && jar.name.endsWith("-win.jar"))
        .map(jar => converter.toPath(jar))
      Seq("--module-path", javafxJars.mkString(java.io.File.pathSeparator),
          "--add-modules", "javafx.controls,javafx.fxml")
    }
  )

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
    Compile / run / javaOptions += s"-Dagridiary.project=${baseDirectory.value.getAbsolutePath}"
  )

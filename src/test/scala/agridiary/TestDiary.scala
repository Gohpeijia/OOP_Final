// Goh Pei Jia | 25128737
// ai-assisted: #8
// why: Run saving tests in a temporary directory without changing any project data.
package agridiary

import java.nio.file.{Files, Path}
import scala.util.Using

private[agridiary] object TestDiary:
  val files = List("plots.csv", "pestInspections.csv", "weather.csv", "treatments.csv", "cropRequirements.csv")

  /** Isolate the sample rows from records added through the app. */
  def prepare(directory: Path): Unit =
    files.foreach: name =>
      val lines = Using.resource(scala.io.Source.fromResource("data/" + name)): file =>
        file.getLines().filterNot(_.endsWith(",User")).toList
      Files.writeString(directory.resolve(name), lines.mkString("", "\n", "\n"))

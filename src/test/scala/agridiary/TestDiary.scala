// Goh Pei Jia | 25128737
// ai-assisted: #11
// why: Run saving tests in a temporary directory without changing any project data.
package agridiary

import java.nio.file.{Files, Path}
import agridiary.model.{FarmData, Repository}
import scala.jdk.CollectionConverters.*
import scala.util.{Failure, Success, Try, Using}

// ai-assisted: #14
// why: All suites use the same frozen sample and clean up even when a screen assertion fails.
/** Test-only storage for JavaFX and service tests. */
private[agridiary] object TestDiary:
  /** A substitute repository that can simulate a failed write. */
  final class Memory(initial: FarmData, failSave: Boolean = false) extends Repository[FarmData]:
    private var snapshot = initial

    override def load(): Try[FarmData] = Success(snapshot)

    override def save(data: FarmData): Try[Unit] =
      if failSave then Failure(new java.io.IOException("Simulated failure"))
      else
        snapshot = data
        Success(())

  /** Each test can edit or delete its own copies of the files. */
  def temp[A](work: Path => A): A =
    val directory = Files.createTempDirectory("agridiary-test-")
    try
      prepare(directory)
      work(directory)
    finally
      Using.resource(Files.list(directory))(_.iterator().asScala.foreach(path => Files.deleteIfExists(path)))
      Files.deleteIfExists(directory)
      ()


  val files = List("plots.csv", "pestInspections.csv", "weather.csv", "treatments.csv", "cropRequirements.csv")

  /** Isolate the sample rows from records added through the app. */
  private def prepare(directory: Path): Unit =
    files.foreach: name =>
      val lines = Using.resource(scala.io.Source.fromResource("fixtures/" + name)): file =>
        file.getLines().toList
      Files.writeString(directory.resolve(name), lines.mkString("", "\n", "\n"))

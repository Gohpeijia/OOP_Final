// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Validate linked records and publish changes only when the CSV write succeeds.
package agridiary.service

import agridiary.model.*
import scalafx.beans.property.ObjectProperty
import scala.util.Try

/** Share validated changes only after a successful save. */
final class FarmService private (repository: Repository[FarmData], initial: FarmData):
  private val state = ObjectProperty[FarmData](initial)

  /** Current immutable snapshot, for one computation or form. */
  def data: FarmData = state.value

  /** Screens subscribe once when their FXML is loaded. */
  def observe(): ObjectProperty[FarmData] = state

  /** Persist the current snapshot. */
  def save(): Try[Unit] = repository.save(data)

  // ai-assisted: #5
  // why: Both forms need the same ID sequence and must select a plot only after storage succeeds.
  /** Create a plot without changing any existing inspection links. */
  def addPlot(name: String, drainage: String, sunlight: String, irrigated: Boolean,
              soilPH: String): Either[FarmError, FarmPlot] =
    val current = data
    for
      _ <- Either.cond(name.strip.nonEmpty, (), FarmError.Invalid("Enter a plot name."))
      _ <- Either.cond(FarmService.Drainage.contains(drainage), (), FarmError.Invalid("Choose the drainage."))
      _ <- Either.cond(FarmService.Sunlight.contains(sunlight), (), FarmError.Invalid("Choose the sunlight."))
      ph <- soilPH.trim.toDoubleOption.filter(value => value >= 0 && value <= 14)
        .toRight(FarmError.Invalid("Enter a soil pH between 0 and 14."))
      id = FarmService.nextId("PL", current.plots.map(_.plotId))
      plot = FarmPlot(id, FarmPlot.formatName(name), drainage, sunlight, irrigated, ph, "User")
      _ <- commit(current.copy(plots = current.plots :+ plot))
    yield plot

  /** Reject invalid changes and leave listeners untouched when saving fails. */
  def commit(next: FarmData): Either[FarmError, Unit] =
    FarmValidation.check(next).flatMap: _ =>
      repository.save(next).toEither.left.map(_ => FarmError.Storage).map: _ =>
        state.value = next

/** Build a service only after all records have loaded successfully. */
object FarmService:
  val Drainage = List("Good", "Moderate", "Poor")
  val Sunlight = List("Full", "Partial", "Shade")

  /** Use the same factory for CSV storage and in-memory tests. */
  def open(repository: Repository[FarmData]): Try[FarmService] =
    repository.load().map(new FarmService(repository, _))

  private[service] def nextId(prefix: String, ids: List[String]): String =
    val next = ids.flatMap(_.stripPrefix(prefix).toIntOption).maxOption.getOrElse(0) + 1
    f"$prefix$next%03d"

  private[service] def replace[A](rows: List[A], item: A, sameId: A => Boolean): List[A] =
    if rows.exists(sameId) then rows.map(row => if sameId(row) then item else row)
    else rows :+ item

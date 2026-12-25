// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Separate reporting and rule selection from the controls that present the results.
package agridiary.service

import agridiary.model.*
import agridiary.model.FarmError.Invalid
import java.time.LocalDate

/** Select by pest and compare like-for-like observations. */
final class TreatmentService(farm: FarmService):
  private val DefaultInterval = 7

  /** The suggested date is editable. */
  def suggestedDue(day: LocalDate): LocalDate = day.plusDays(DefaultInterval)

  /** Offer only later inspections on the same plot using the same method. */
  def candidates(first: PestInspection, date: LocalDate): List[PestInspection] =
    farm.data.inspections.filter(item => item.date.isAfter(date) && FarmValidation.comparable(first, item))

  /** Never invent missing weather. */
  def recommend(item: PestInspection): String =
    val weather = farm.data.weather.find(_.date == item.date)
    (TreatmentService.rules.get(item.pest), weather) match
      case _ if item.affected == 0 => "No pests detected. Continue routine checks."
      case (Some(rule), Some(record)) => s"${record.weather}, ${record.soil} soil. " + rule.recommend(item, record)
      case (_, None) => "No weather for this date. Add a weather record for advice."
      case _ => "No rule available for this pest."

  /** Percentage-point change, negative for a fall. */
  def compareRates(first: PestInspection, later: PestInspection): Option[Double] =
    for
      before <- first.infestationRate()
      after <- later.infestationRate()
      if FarmValidation.comparable(first, later)
    yield after - before

  /** Relative reduction needs a nonzero baseline. */
  def outcome(first: PestInspection, later: Option[PestInspection]): String =
    val result = for
      next <- later
      before <- first.infestationRate()
      after <- next.infestationRate()
      difference <- compareRates(first, next)
    yield
      val reduction = if before > 0 then f"   |   Relative reduction: ${-difference / before * 100}%.1f%%" else ""
      f"$before%.1f%% to $after%.1f%%   |   Change: $difference%+.1f percentage points" + reduction
    result.getOrElse(if later.isEmpty then "Follow-up pending" else "Insufficient comparable data")

  /** Link an action to the original sighting and optionally a follow-up. */
  def record(previous: Option[TreatmentRecord], first: Option[PestInspection], date: Option[LocalDate],
             action: String, later: Option[PestInspection], due: Option[LocalDate], notes: String): Either[FarmError, Unit] =
    val records = farm.data.treatments
    for
      initial <- first.toRight(Invalid("Select an initial inspection."))
      day <- date.toRight(Invalid("Choose the treatment date."))
      deadline <- due.toRight(Invalid("Choose the follow-up due date."))
      id = previous.fold(FarmService.nextId("T", records.map(_.treatmentId)))(_.treatmentId)
      row = TreatmentRecord(id, initial.inspectionId, day, action.trim, later.map(_.inspectionId),
        deadline, notes.trim, previous.fold("User")(_.source))
      _ <- farm.commit(farm.data.copy(treatments = FarmService.replace(records, row, _.treatmentId == id)))
    yield ()

  /** Remove the action without removing either observation. */
  def delete(item: TreatmentRecord): Either[FarmError, Unit] =
    farm.commit(farm.data.copy(treatments = farm.data.treatments.filterNot(_.treatmentId == item.treatmentId)))

/** The list of supported pests survives deletion of the last sighting of a species. */
object TreatmentService:
  private val rules: Map[String, PestTreatmentStrategy] = Map(
    "Aphids" -> new AphidStrategy, "Slugs" -> new SlugStrategy, "SpiderMites" -> new SpiderMiteStrategy)

  /** Retain imported pest names even when they lack a treatment rule. */
  def pests(data: FarmData): List[String] =
    (rules.keySet ++ data.inspections.map(_.pest)).toList.sorted

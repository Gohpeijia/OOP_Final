// Goh Pei Jia | 25128737
// ai-assisted: #3
// why: Match advice to the inspection date and compare rates only for compatible inspections.
package agridiary.service

import agridiary.model.*
import agridiary.model.FarmError.Invalid
import java.time.LocalDate

/** Select by pest and compare like-for-like observations. */
final class TreatmentService(farm: FarmService):
  private val DefaultInterval = 7

  /** The suggested date is editable. */
  def suggestedDue(day: LocalDate): LocalDate = day.plusDays(DefaultInterval)

  // ai-assisted: #14
  // why: The service decides which follow-ups are possible. The screen only renders the result.
  /** Explain missing inputs before searching the diary for a comparable inspection. */
  def followUpPlan(first: Option[PestInspection], action: Option[LocalDate]): TreatmentService.FollowUp =
    import TreatmentService.FollowUp.*
    (first, action) match
      case (None, _) => ChooseInitial
      case (Some(row), _) if !row.isSighting => NoSighting
      case (Some(row), Some(day)) if !day.isBefore(row.date) =>
        // ai-assisted: #18
        // why: Tell the user which details are missing before looking for a later inspection.
        val missing = row.missingComparisonFields
        if missing.nonEmpty then Incomplete(row.inspectionId, missing)
        else candidates(row, day) match
          case Nil => Waiting(row, farm.data.plotName(row.plotId), day.plusDays(1))
          case matches => Available(matches)
      case _ => InvalidDate

  /** Offer only later inspections on the same plot using the same method. */
  def candidates(first: PestInspection, date: LocalDate): List[PestInspection] =
    farm.data.inspections.filter(item => FarmValidation.eligible(first, item, date))

  /** Never invent missing weather. */
  def recommend(item: PestInspection): String =
    val weather = farm.data.weatherOn(item.date)
    (TreatmentService.rules.get(item.pest), weather) match
      case _ if !item.isSighting => "No pests detected. Continue routine checks."
      case (Some(rule), Some(record)) => s"${record.weather}, ${record.soil} soil. " + rule.recommend(item, record)
      case (_, None) => "No weather for this date. Add a weather record for advice."
      case _ => "No rule available for this pest."

  // ai-assisted: #18
  // why: Apply the same comparison rules to calculated rates and selectable follow-ups.
  private def rates(first: PestInspection, later: PestInspection): Option[(Double, Double)] =
    for
      before <- first.infestationRate()
      if first.comparableWith(later)
      after <- later.infestationRate()
    yield (before, after)

  /** Percentage-point change, negative for a fall. */
  def compareRates(first: PestInspection, later: PestInspection): Option[Double] =
    rates(first, later).map((before, after) => after - before)

  /** Relative reduction needs a nonzero baseline. */
  def outcome(first: PestInspection, later: Option[PestInspection]): String =
    val result = later.flatMap(next => rates(first, next)).map: (before, after) =>
      val difference = after - before
      // ai-assisted: #18
      // why: Subtract the later rate from the initial rate so equal rates display a reduction of 0.0%.
      val reduction = if before > 0 then f"   |   Relative reduction: ${(before - after) / before * 100}%.1f%%" else ""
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
        deadline, notes.trim)
      _ <- farm.commit(farm.data.copy(treatments = FarmService.replace(records, row, _.treatmentId == id)))
    yield ()

  /** Remove the action without removing either observation. */
  def delete(item: TreatmentRecord): Either[FarmError, Unit] =
    farm.commit(farm.data.copy(treatments = farm.data.treatments.filterNot(_.treatmentId == item.treatmentId)))

/** The list of supported pests survives deletion of the last sighting of a species. */
object TreatmentService:
  /** Each case identifies one reason why a link is available or still pending. */
  enum FollowUp:
    case ChooseInitial, NoSighting, InvalidDate
    case Incomplete(id: String, fields: List[String])
    case Waiting(row: PestInspection, plot: String, earliest: LocalDate)
    case Available(choices: List[PestInspection])

  private val rules: Map[String, PestTreatmentStrategy] = Map(
    "Aphids" -> new AphidStrategy, "Slugs" -> new SlugStrategy, "SpiderMites" -> new SpiderMiteStrategy)

  /** Retain imported pest names even when they lack a treatment rule. */
  def pests(data: FarmData): List[String] =
    (rules.keySet ++ data.inspections.map(_.pest)).toList.sorted

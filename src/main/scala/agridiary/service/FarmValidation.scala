// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Validate IDs and cross-record links before any change reaches the repository.
package agridiary.service

import agridiary.model.*
import agridiary.model.FarmError.Invalid
import java.time.LocalDate

/** Check whole-snapshot constraints so edits cannot break existing treatment links. */
private[service] object FarmValidation:
  // ai-assisted: #14
  // why: Reject invalid snapshots at every repository boundary, including imports and test stores.
  /** Translate domain errors for the Try-based repository interface. */
  def requireValid(data: FarmData): Unit =
    check(data).fold(error => throw new IllegalArgumentException(error.message), identity)

  private def unique(values: List[String]): Boolean =
    values.forall(!_.isBlank) && values.distinct.size == values.size

  private def uniqueNames(names: List[String]): Boolean =
    unique(names.map(_.strip.toLowerCase(java.util.Locale.ROOT)))

  /** Validate both loaded records and changes made through the forms. */
  def check(data: FarmData): Either[FarmError, Unit] =
    if !unique(data.inspections.map(_.inspectionId)) || !unique(data.treatments.map(_.treatmentId)) ||
        !unique(data.weather.map(_.weatherId)) || !unique(data.plots.map(_.plotId)) then
      Left(Invalid("Record IDs must be unique."))
    // ai-assisted: #8
    // why: A plot name is the only identifier shown in the selectors.
    else if !uniqueNames(data.plots.map(_.plotName)) then
      Left(Invalid("Choose a unique plot name. This name is already in use."))
    // ai-assisted: #18
    // why: Each crop needs one unambiguous range with finite limits in the correct order.
    else if data.requirements.isEmpty || !uniqueNames(data.requirements.map(_.crop)) ||
        !data.requirements.forall(_.validRange) then
      Left(Invalid("Provide unique crop names and valid minimum and maximum temperatures."))
    else if data.plots.exists(plot => !FarmPlot.validPH(plot.soilPH) ||
        !FarmService.Drainage.contains(plot.drainageCondition) || !FarmService.Sunlight.contains(plot.sunlight)) then
      Left(Invalid("Check the plot drainage, sunlight and soil pH."))
    else if !data.weather.forall(WeatherRecord.valid) then
      Left(Invalid("Check the weather, temperature, rain level and soil condition."))
    else if data.weather.distinctBy(_.date).size != data.weather.size then
      Left(Invalid("Weather already exists for this date. Select that row to edit it."))
    else if data.inspections.exists(item => !validInspection(item, data)) then
      Left(Invalid("Check the plot and counts. Affected must be between zero and the number inspected."))
    else
      data.treatments.foldLeft[Either[FarmError, Unit]](Right(())): (result, treatment) =>
        result.flatMap(_ => checkTreatment(treatment, data))

  private def validInspection(item: PestInspection, data: FarmData): Boolean =
    val original = item.source == "Original"
    !item.crop.isBlank && !item.pest.isBlank && item.affected >= 0 &&
      item.plotId.fold(original)(id => data.plots.exists(_.plotId == id)) &&
      item.inspected.fold(original)(total => total > 0 && item.affected <= total)

  // ai-assisted: #18
  // why: Recheck linked inspections on every edit so a missing sample size cannot invalidate a comparison.
  /** The day of treatment is too early to serve as a follow-up. */
  def eligible(first: PestInspection, later: PestInspection, actionDay: LocalDate): Boolean =
    first.isSighting && !actionDay.isBefore(first.date) && later.date.isAfter(actionDay) && first.comparableWith(later)

  private def checkTreatment(item: TreatmentRecord, data: FarmData): Either[FarmError, Unit] =
    data.inspection(item.initialInspectionId) match
      case None => Left(Invalid("This inspection is used by a treatment. Keep it or remove the treatment first."))
      case Some(initial) if item.treatment.trim.isEmpty || !initial.isSighting =>
        Left(Invalid("Select a positive sighting and enter the action taken."))
      case Some(initial) if item.treatmentDate.isBefore(initial.date) ||
          item.followUpDueDate.isBefore(item.treatmentDate) =>
        Left(Invalid("Check the order of the inspection, treatment and due dates."))
      case Some(initial) =>
        val linked = item.followUpInspectionId.forall: id =>
          data.inspection(id).exists(later => eligible(initial, later, item.treatmentDate))
        Either.cond(linked, (), Invalid("Both inspections need sample sizes and matching crop, pest, plot and method. " +
          "The follow-up must be after treatment."))

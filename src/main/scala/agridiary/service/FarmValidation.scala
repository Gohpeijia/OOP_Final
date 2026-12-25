// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Validate linked records and publish changes only when the CSV write succeeds.
package agridiary.service

import agridiary.model.*
import agridiary.model.FarmError.Invalid

/** Check whole-snapshot constraints so edits cannot break existing treatment links. */
private[service] object FarmValidation:
  private def unique(values: List[String]): Boolean =
    values.forall(_.nonEmpty) && values.distinct.size == values.size

  /** Validate both loaded records and changes made through the forms. */
  def check(data: FarmData): Either[FarmError, Unit] =
    if !unique(data.inspections.map(_.inspectionId)) || !unique(data.treatments.map(_.treatmentId)) ||
        !unique(data.weather.map(_.weatherId)) || !unique(data.plots.map(_.plotId)) then
      Left(Invalid("Record IDs must be unique."))
    // ai-assisted: #5
    // why: A plot name is the only identifier shown in the selectors.
    else if !unique(data.plots.map(_.plotName.strip.toLowerCase(java.util.Locale.ROOT))) then
      Left(Invalid("Choose a unique plot name. This name is already in use."))
    else if data.weather.distinctBy(_.date).size != data.weather.size then
      Left(Invalid("Weather already exists for this date. Select that row to edit it."))
    else if data.inspections.exists(item => !validInspection(item, data)) then
      Left(Invalid("Check the plot and counts. Affected must be between zero and the number inspected."))
    else
      data.treatments.foldLeft[Either[FarmError, Unit]](Right(())): (result, treatment) =>
        result.flatMap(_ => checkTreatment(treatment, data))

  private def validInspection(item: PestInspection, data: FarmData): Boolean =
    val original = item.source == "Original"
    item.crop.nonEmpty && item.pest.nonEmpty && item.affected >= 0 &&
      item.plotId.fold(original)(id => data.plots.exists(_.plotId == id)) &&
      item.inspected.fold(original)(total => total > 0 && item.affected <= total)

  /** A comparison must follow the same sampling protocol on the same plot. */
  def comparable(first: PestInspection, later: PestInspection): Boolean =
    first.plotId.nonEmpty && first.plotId == later.plotId && first.pest == later.pest &&
      first.crop == later.crop && first.inspectionMethod.nonEmpty &&
      first.inspectionMethod == later.inspectionMethod && later.date.isAfter(first.date)

  private def checkTreatment(item: TreatmentRecord, data: FarmData): Either[FarmError, Unit] =
    data.inspection(item.initialInspectionId) match
      case None => Left(Invalid("This inspection is used by a treatment. Keep it or remove the treatment first."))
      case Some(initial) if item.treatment.trim.isEmpty || initial.affected == 0 =>
        Left(Invalid("Select a positive sighting and enter the action taken."))
      case Some(initial) if item.treatmentDate.isBefore(initial.date) ||
          item.followUpDueDate.isBefore(item.treatmentDate) =>
        Left(Invalid("Check the order of the inspection, treatment and due dates."))
      case Some(initial) =>
        val linked = item.followUpInspectionId.forall: id =>
          data.inspection(id).exists(later => comparable(initial, later) && later.date.isAfter(item.treatmentDate))
        Either.cond(linked, (), Invalid("Keep a later follow-up with the same crop, pest, plot and sampling method."))

// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Make the same data checks available to forms and tests.
package agridiary.service

import agridiary.model.*
import agridiary.model.FarmError.Invalid
import java.time.LocalDate

/** Search all observations, but count only positive sightings. */
final class PestAnalysisService(farm: FarmService):
  // ai-assisted: #11
  // why: An older inspection can have a known plot but no recorded sampling method.
  val defaultMethod = "Random sample"
  def samplingMethods: List[String] =
    val standard = List(defaultMethod, "Full inspection", "Systematic sampling")
    val recorded = farm.data.inspections.map(_.inspectionMethod).filterNot(_.isBlank)
    (standard ++ recorded).distinct

  /** Match names, IDs and notes in an inclusive date range. */
  def search(query: String, start: Option[LocalDate], end: Option[LocalDate]): List[PestInspection] =
    farm.data.inspections.filter: row =>
      val text = s"$row ${farm.data.plotName(row.plotId)} ${row.notes}"
      text.toLowerCase.contains(query.trim.toLowerCase) &&
        start.forall(!row.date.isBefore(_)) && end.forall(!row.date.isAfter(_))

  /** Keep the rows behind each crop total. */
  def groupByCrop(rows: List[PestInspection] = farm.data.inspections): Map[String, List[PestInspection]] =
    rows.filter(_.affected > 0).groupBy(_.crop)

  /** Keep the rows behind each pest total. */
  def groupByPest(rows: List[PestInspection] = farm.data.inspections): Map[String, List[PestInspection]] =
    rows.filter(_.affected > 0).groupBy(_.pest)

  /** Distinguish checks without detections from positive sightings. */
  def totals(rows: List[PestInspection]): String =
    val affected = rows.map(_.affected.toLong).sum
    s"Inspections: ${rows.size}   |   Sightings: ${rows.count(_.affected > 0)}   |   Total affected across inspections: $affected"

  /** Permit incomplete original observations without inventing sample sizes. */
  def saveInspection(previous: Option[PestInspection], date: Option[LocalDate], crop: String,
                     pest: String, plot: Option[FarmPlot], affected: String, inspected: String,
                     notes: String, samplingMethod: Option[String] = None): Either[FarmError, Unit] =
    val existing = farm.data.inspections
    val legacy = previous.exists(_.source == "Original")
    val total = inspected.trim.toIntOption
    for
      day <- date.toRight(Invalid("Choose the inspection date."))
      _ <- Either.cond(crop.nonEmpty && pest.nonEmpty, (), Invalid("Choose a crop and pest."))
      _ <- Either.cond(plot.nonEmpty || legacy, (), Invalid("Choose a plot."))
      count <- affected.trim.toIntOption.toRight(Invalid("Enter a whole number of affected plants."))
      _ <- Either.cond(total.exists(_ > 0) || (legacy && inspected.isBlank), (),
        Invalid("Enter a positive whole number of inspected plants."))
      id = previous.map(_.inspectionId).getOrElse(FarmService.nextId("P", existing.map(_.inspectionId)))
      item = PestInspection(id, day, plot.map(_.plotId), crop, pest, count, total,
        previous.fold("")(_.growthStage), previous.fold("")(_.damageLevel),
        samplingMethod.getOrElse(previous.fold(defaultMethod)(_.inspectionMethod)).trim,
        notes.trim, previous.fold("User")(_.source))
      _ <- farm.commit(farm.data.copy(inspections = FarmService.replace(existing, item, _.inspectionId == id)))
    yield ()

  /** Whole-farm validation prevents deleting either end of a treatment. */
  def delete(item: PestInspection): Either[FarmError, Unit] =
    farm.commit(farm.data.copy(inspections = farm.data.inspections.filterNot(_.inspectionId == item.inspectionId)))

// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Use one set of inspections for searches and crop and pest totals.
package agridiary.service

import agridiary.model.*
import agridiary.model.FarmError.Invalid
import java.time.LocalDate

/** Search all observations, but count only positive sightings. */
final class PestAnalysisService(farm: FarmService):
  // ai-assisted: #1
  // why: An older inspection can have a known plot but no recorded sampling method.
  val defaultMethod = "Random sample"
  /** Offer standard methods and retain the names used in imported inspections. */
  def samplingMethods: List[String] =
    val standard = List(defaultMethod, "Full inspection", "Systematic sampling")
    // ai-assisted: #22
    // why: Keep the placeholder out of the list of actual sampling methods.
    val recorded = farm.data.inspections.map(_.inspectionMethod).filter(PestInspection.knownMethod)
    (standard ++ recorded).distinct

  // ai-assisted: #14
  // why: Share inclusive date boundaries with the dashboard and normalise the query once.
  /** Match names, IDs and notes in an inclusive date range. */
  def search(query: String, start: Option[LocalDate], end: Option[LocalDate]): List[PestInspection] =
    val range = DateRange(start, end)
    val term = query.trim.replaceAll("(?i)spider +mite", "SpiderMite").toLowerCase(java.util.Locale.ROOT)
    farm.data.inspections.filter: row =>
      val text = s"$row ${farm.data.plotName(row.plotId)} ${row.notes}"
      range.contains(row.date) && text.toLowerCase(java.util.Locale.ROOT).contains(term)

  /** Prepare all three tabs from one search, including zero checks only in the full list. */
  def results(query: String, start: Option[LocalDate], end: Option[LocalDate]): PestAnalysisService.Results =
    val rows = search(query, start, end).sortBy(_.date).reverse
    PestAnalysisService.Results(rows, groupByCrop(rows), groupByPest(rows))

  /** Keep the rows behind each crop total. */
  def groupByCrop(rows: List[PestInspection] = farm.data.inspections): Map[String, List[PestInspection]] =
    rows.filter(_.isSighting).groupBy(_.crop)

  /** Keep the rows behind each pest total. */
  def groupByPest(rows: List[PestInspection] = farm.data.inspections): Map[String, List[PestInspection]] =
    rows.filter(_.isSighting).groupBy(_.pest)

  /** Distinguish checks without detections from positive sightings. */
  def totals(rows: List[PestInspection]): String =
    val affected = rows.map(_.affected.toLong).sum
    s"Inspections: ${rows.size}   |   Sightings: ${rows.count(_.isSighting)}   |   Total affected across inspections: $affected"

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
        previous.fold("")(_.damageLevel),
        samplingMethod.getOrElse(previous.fold(defaultMethod)(_.inspectionMethod)).trim,
        notes.trim, previous.fold("User")(_.source))
      _ <- farm.commit(farm.data.copy(inspections = FarmService.replace(existing, item, _.inspectionId == id)))
    yield ()

  /** Whole-farm validation prevents deleting either end of a treatment. */
  def delete(item: PestInspection): Either[FarmError, Unit] =
    farm.commit(farm.data.copy(inspections = farm.data.inspections.filterNot(_.inspectionId == item.inspectionId)))

/** Immutable results shared by the inspection table and its group selectors. */
object PestAnalysisService:
  /** Each group retains its newest-first order when the selected tab changes. */
  final case class Results(all: List[PestInspection], byCrop: Map[String, List[PestInspection]],
                           byPest: Map[String, List[PestInspection]])

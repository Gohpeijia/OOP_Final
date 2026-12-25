// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Separate reporting and rule selection from the controls that present the results.
package agridiary.service

import agridiary.model.*
import java.time.LocalDate

/** Derive both charts from the same selected sightings. */
final class DashboardService(farm: FarmService):
  val intervals = List("Daily", "Weekly", "Monthly")

  /** Weather is farm-wide, so only dates affect the rain count. */
  def report(start: Option[LocalDate], end: Option[LocalDate], crop: Option[String],
             pest: Option[String], plot: Option[FarmPlot], interval: String): DashboardService.Report =
    def inRange(date: LocalDate): Boolean =
      start.forall(!date.isBefore(_)) && end.forall(!date.isAfter(_))
    val rows = farm.data.inspections.filter: row =>
      row.affected > 0 && inRange(row.date) && crop.forall(_ == row.crop) &&
        pest.forall(_ == row.pest) && plot.forall(area => row.plotId.contains(area.plotId))
    val rainy = farm.data.weather.count(row => inRange(row.date) && row.weather == "Rain")
    // ai-assisted: #9
    // why: Each point and its breakdown must count exactly the same filtered inspections.
    val periods = rows.groupBy(row => periodStart(row.date, interval))
    val breakdown = periods.map((day, group) => day -> group.groupMapReduce(_.pest)(_ => 1)(_ + _))
    DashboardService.Report(summarise(rows, rainy), rows.groupMapReduce(_.pest)(_ => 1)(_ + _), breakdown)

  private def periodStart(day: LocalDate, interval: String): LocalDate = interval match
    case "Monthly" => day.withDayOfMonth(1)
    case "Weekly" => day.minusDays(day.getDayOfWeek.getValue - 1L)
    case _ => day

  /** Monday is day one even when a week spans New Year. */
  def groupByWeek(rows: List[PestInspection]): Map[LocalDate, Int] =
    rows.groupMapReduce(row => periodStart(row.date, "Weekly"))(_ => 1)(_ + _)

  /** Recorded counts can include repeated observations of a plant. */
  def summarise(rows: List[PestInspection], rainy: Int): String =
    s"Sightings: ${rows.size}   |   Total affected across inspections: ${rows.map(_.affected.toLong).sum}   |   Rainy days: $rainy"

/** Results are independent of the chart library. */
object DashboardService:
  /** Sorted time points keep the category axis in date order. */
  final case class Report(summary: String, byPest: Map[String, Int], pestsByPeriod: Map[LocalDate, Map[String, Int]]):
    val trend: List[(LocalDate, Int)] =
      pestsByPeriod.toList.sortBy(_._1).map((day, pests) => day -> pests.values.sum)

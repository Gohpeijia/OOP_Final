// Goh Pei Jia | 25128737
// ai-assisted: #5
// why: Count sightings for both charts while keeping the rain count independent of crop filters.
package agridiary.service

import agridiary.model.*
import java.time.LocalDate

/** Derive both charts from the same selected sightings. */
final class DashboardService(farm: FarmService):
  // ai-assisted: #14
  // why: Use one set of calendar intervals for grouping and labelling chart points.
  import DashboardService.*
  val intervals = List(Daily, Weekly, Monthly)

  /** Weather is farm-wide, so only dates affect the rain count. */
  def report(start: Option[LocalDate], end: Option[LocalDate], crop: Option[String],
             pest: Option[String], plot: Option[FarmPlot], interval: String): DashboardService.Report =
    val range = DateRange(start, end)
    val rows = farm.data.inspections.filter: row =>
      row.isSighting && range.contains(row.date) && crop.forall(_ == row.crop) &&
        pest.forall(_ == row.pest) && plot.forall(area => row.plotId.contains(area.plotId))
    val rainy = farm.data.weather.count(row => range.contains(row.date) && row.isRainy)
    // ai-assisted: #12
    // why: Each point and its breakdown must count exactly the same filtered inspections.
    val periods = rows.groupBy(row => periodStart(row.date, interval))
    def counts(group: List[PestInspection]) = group.groupMapReduce(_.pest)(_ => 1)(_ + _)
    val breakdown = periods.map((day, group) => day -> counts(group))
    Report(summarise(rows, rainy), counts(rows), breakdown, range, interval)

  private def periodStart(day: LocalDate, interval: String): LocalDate = interval match
    case Monthly => day.withDayOfMonth(1)
    case Weekly => day.minusDays(day.getDayOfWeek.getValue - 1L)
    case _ => day

  /** Monday is day one even when a week spans New Year. */
  def groupByWeek(rows: List[PestInspection]): Map[LocalDate, Int] =
    rows.filter(_.isSighting).groupMapReduce(row => periodStart(row.date, Weekly))(_ => 1)(_ + _)

  /** Recorded counts can include repeated observations of a plant. */
  def summarise(rows: List[PestInspection], rainy: Int): String =
    s"Sightings: ${rows.size}   |   Total affected across inspections: ${rows.map(_.affected.toLong).sum}   |   Rainy days: $rainy"

/** Results are independent of the chart library. */
object DashboardService:
  val Daily = "Daily"
  val Weekly = "Weekly"
  val Monthly = "Monthly"

  /** Sorted time points keep the category axis in date order. */
  final case class Report(summary: String, byPest: Map[String, Int], pestsByPeriod: Map[LocalDate, Map[String, Int]],
                          range: DateRange, interval: String):
    val total: Int = byPest.values.sum

    /** Return the percentage of filtered sightings for one pest, including an empty report. */
    def percentage(pest: String): Double =
      if total == 0 then 0.0 else byPest.getOrElse(pest, 0) * 100.0 / total

    /** Limit labels for partial weeks and months to the dates included in this report. */
    def periodBounds(first: LocalDate): (LocalDate, LocalDate) =
      val last = interval match
        case Weekly => first.plusWeeks(1).minusDays(1)
        case Monthly => first.withDayOfMonth(first.lengthOfMonth())
        case _ => first
      range.clip(first, last)

    val trend: List[(LocalDate, Int)] =
      pestsByPeriod.toList.sortBy(_._1).map((day, pests) => day -> pests.values.sum)

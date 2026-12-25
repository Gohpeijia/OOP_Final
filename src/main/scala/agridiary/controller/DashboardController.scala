// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Use observable diary changes to keep charts and the planting checklist current.
package agridiary.controller

import agridiary.model.*
import agridiary.service.*
import javafx.fxml.FXML
// FXMLLoader assigns these fields and invokes handlers by reflection.
import scala.annotation.nowarn
import javafx.scene.control.*
import scala.compiletime.uninitialized
import javafx.scene.Node
import javafx.scene.chart.{LineChart, NumberAxis, PieChart, XYChart}
import javafx.util.Duration
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import scalafx.scene.{chart as charts}
import scalafx.collections.ObservableBuffer
import scala.jdk.CollectionConverters.*

/** Bind the chart data lists once and update them together on every commit or filter change. */
final class DashboardController(farm: FarmService):
  import Controls.*
  private val service = new DashboardService(farm)
  private val slices = ObservableBuffer.empty[PieChart.Data]
  private val points = ObservableBuffer.empty[XYChart.Data[String, Number]]
  @FXML @nowarn("msg=unset private variable") private var fromDate: DatePicker = uninitialized
  @FXML @nowarn("msg=unset private variable") private var untilDate: DatePicker = uninitialized
  @FXML @nowarn("msg=unset private variable") private var interval: ComboBox[String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var crop: ComboBox[String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var pest: ComboBox[String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var plot: ComboBox[FarmPlot] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var summary: Label = uninitialized
  @FXML @nowarn("msg=unset private variable") private var pie: PieChart = uninitialized
  @FXML @nowarn("msg=unset private variable") private var trend: LineChart[String, Number] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var sightingsAxis: NumberAxis = uninitialized

  @FXML private[controller] def initialize(): Unit =
    Workbook.dates(fromDate, untilDate)
    Workbook.pestChoices(pest)
    val series = new charts.XYChart.Series[String, Number]()
    series.data = points
    val lineChart = new charts.LineChart[String, Number](trend)
    val pieChart = new charts.PieChart(pie)
    lineChart.data = series
    pieChart.data = slices
    items(interval, service.intervals, service.intervals.headOption)
    items(crop, farm.data.requirements.map(_.crop))
    items(pest, TreatmentService.pests(farm.data))
    plotChoices(plot, farm)
    observeFilters()
    changeFilters()

  private def observeFilters(): Unit =
    changed(fromDate.valueProperty())(changeFilters())
    changed(untilDate.valueProperty())(changeFilters())
    changed(interval.valueProperty())(changeFilters())
    changed(crop.valueProperty())(changeFilters())
    changed(pest.valueProperty())(changeFilters())
    changed(plot.valueProperty())(changeFilters())
    farm.observe().onChange((_, _, _) => changeFilters())

  @FXML private[controller] def changeFilters(): Unit =
    val report = service.report(Option(fromDate.getValue), Option(untilDate.getValue),
      Option(crop.getValue), Option(pest.getValue), Option(plot.getValue), text(interval))
    val message =
      if !datesValid(fromDate, untilDate) then "From must be on or before To."
      else if report.byPest.isEmpty then "No sightings match these filters.   " + report.summary
      else report.summary
    summary.setText(message)
    updatePie(report)
    updateTrend(report)

  // ai-assisted: #9
  // why: Filters replace the chart nodes, so install fresh details after updating each data list.
  private def updatePie(report: DashboardService.Report): Unit =
    val total = report.byPest.values.sum
    val parts = report.byPest.toList.sortBy(_._1).map: (name, count) =>
      val percent = String.format(Locale.ENGLISH, "%.1f%%", Double.box(count * 100.0 / total))
      val label = Workbook.pestName(name)
      val slice = new PieChart.Data(s"$label ($count) · $percent", count.toDouble)
      slice -> s"$label\n$count of $total sightings ($percent)"
    slices.delegate.setAll(parts.map(_._1).asJava)
    parts.foreach: (slice, detail) =>
      slice.getNode.setPickOnBounds(false)
      hover(slice.getNode, detail)

  private def updateTrend(report: DashboardService.Report): Unit =
    val unit = text(interval)
    val axisLabel = unit match
      case "Monthly" => "Month"
      case "Weekly" => "Week starting Monday"
      case _ => "Date"
    trend.getXAxis.setLabel(axisLabel)
    val multipleYears = report.trend.map(_._1.getYear).distinct.size > 1
    val pattern = if unit == "Monthly" then "MMM uuuu" else if multipleYears then "d MMM uu" else "d MMM"
    val shortDate = DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH)
    val entries = report.trend.map: (day, count) =>
      val point = new XYChart.Data[String, Number](shortDate.format(day), Int.box(count))
      val pests = report.pestsByPeriod(day).toList.sortBy(_._1).map: (name, number) =>
        s"${Workbook.pestName(name)}: $number"
      val amount = if count == 1 then "1 sighting" else s"$count sightings"
      point -> (periodLabel(day, unit) + "\n" + amount + "\n" + pests.mkString("\n"))
    val peak = report.trend.map(_._2).maxOption.getOrElse(0)
    val step = math.max(1, math.ceil(peak / 5.0).toInt)
    sightingsAxis.setTickUnit(step.toDouble)
    sightingsAxis.setUpperBound(((peak / step + 1) * step).toDouble)
    points.delegate.setAll(entries.map(_._1).asJava)
    entries.foreach((point, detail) => hover(point.getNode, detail))

  /** Limit a week or month to the selected dates, including partial periods. */
  private def periodLabel(day: LocalDate, unit: String): String =
    val end = unit match
      case "Weekly" => day.plusDays(6)
      case "Monthly" => day.withDayOfMonth(day.lengthOfMonth())
      case _ => day
    val first = Option(fromDate.getValue).filter(_.isAfter(day)).getOrElse(day)
    val last = Option(untilDate.getValue).filter(_.isBefore(end)).getOrElse(end)
    val date = DateTimeFormatter.ofPattern("d MMM uuuu", Locale.ENGLISH)
    if first == last then date.format(first) else s"${date.format(first)} – ${date.format(last)}"

  private def hover(node: Node, detail: String): Unit =
    val tip = new Tooltip(detail)
    tip.getStyleClass.add("chart-detail")
    tip.setShowDelay(Duration.millis(120))
    tip.setShowDuration(Duration.INDEFINITE)
    node.setAccessibleHelp(detail)
    Tooltip.install(node, tip)

  @FXML private[controller] def resetFilters(): Unit =
    resetDates(fromDate, untilDate)
    crop.getSelectionModel.clearSelection()
    pest.getSelectionModel.clearSelection()
    plot.getSelectionModel.clearSelection()
    interval.getSelectionModel.selectFirst()

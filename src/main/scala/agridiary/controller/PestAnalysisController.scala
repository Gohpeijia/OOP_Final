// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Keep editing and filtering separate from persistence and the rules for each record.
package agridiary.controller

import agridiary.model.*
import agridiary.service.*
import javafx.fxml.FXML
// FXMLLoader assigns these fields and invokes handlers by reflection.
import scala.annotation.nowarn
import javafx.scene.control.*
import scala.compiletime.uninitialized
import java.time.LocalDate

/** Inspection form with searchable records and two grouped views. */
final class PestAnalysisController(farm: FarmService, openPlot: ComboBox[FarmPlot] => Unit)
    extends RecordEditor[PestInspection]:
  import Controls.*
  private val service = new PestAnalysisService(farm)
  @FXML @nowarn("msg=unset private variable") private var day: DatePicker = uninitialized
  @FXML @nowarn("msg=unset private variable") private var fromDate: DatePicker = uninitialized
  @FXML @nowarn("msg=unset private variable") private var untilDate: DatePicker = uninitialized
  @FXML @nowarn("msg=unset private variable") private var crop: ComboBox[String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var pest: ComboBox[String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var byCrop: ComboBox[String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var byPest: ComboBox[String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var plot: ComboBox[FarmPlot] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var samplingMethod: ComboBox[String] = uninitialized
  private val UnknownMethod = "Unknown"
  @FXML @nowarn("msg=unset private variable") private var affected: TextField = uninitialized
  @FXML @nowarn("msg=unset private variable") private var inspected: TextField = uninitialized
  @FXML @nowarn("msg=unset private variable") private var notes: TextField = uninitialized
  @FXML @nowarn("msg=unset private variable") private var query: TextField = uninitialized
  @FXML @nowarn("msg=unset private variable") private var groups: TabPane = uninitialized
  @FXML @nowarn("msg=unset private variable") private var summary: Label = uninitialized
  @FXML @nowarn("msg=unset private variable") private var records: TableView[PestInspection] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var idColumn: TableColumn[PestInspection, String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var cropColumn: TableColumn[PestInspection, String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var pestColumn: TableColumn[PestInspection, String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var plotColumn: TableColumn[PestInspection, String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var totalColumn: TableColumn[PestInspection, String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var rateColumn: TableColumn[PestInspection, String] = uninitialized
  // ai-assisted: #2
  // why: A worksheet row number changes with sorting. The inspection ID stays fixed.
  @FXML @nowarn("msg=unset private variable") private var numbers: TableColumn[PestInspection, PestInspection] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var count: Label = uninitialized
  @FXML @nowarn("msg=unset private variable") private var dayColumn: TableColumn[PestInspection, LocalDate] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var affectedColumn: TableColumn[PestInspection, Int] = uninitialized

  @FXML private[controller] def initialize(): Unit =
    columns()
    Workbook.dates(day, fromDate, untilDate)
    Workbook.pestChoices(pest, byPest)
    bindGroup(byCrop, 1)
    bindGroup(byPest, 2)
    items(crop, farm.data.requirements.map(_.crop))
    items(pest, TreatmentService.pests(farm.data))
    items(samplingMethod, UnknownMethod :: service.samplingMethods)
    plotChoices(plot, farm)
    selected(records.getSelectionModel)(populate)
    observeFilters()
    newRecord()
    refresh()

  @FXML private[controller] def addPlot(): Unit = openPlot(plot)

  private def observeFilters(): Unit =
    changed(query.textProperty())(refresh())
    changed(fromDate.valueProperty())(refresh())
    changed(untilDate.valueProperty())(refresh())
    changed(groups.getSelectionModel.selectedIndexProperty())(display())
    changed(byCrop.valueProperty())(display())
    changed(byPest.valueProperty())(display())
    farm.observe().onChange((_, before, after) => if before.inspections != after.inspections then refresh())

  private def bindGroup(box: ComboBox[String], index: Int): Unit =
    box.visibleProperty().bind(groups.getSelectionModel.selectedIndexProperty().isEqualTo(index))
    box.managedProperty().bind(box.visibleProperty())

  private def columns(): Unit =
    Workbook.sheet(records, numbers, dayColumn)
    column(idColumn)(_.inspectionId)
    column(dayColumn)(_.date)
    column(cropColumn)(_.crop)
    column(pestColumn)(row => Workbook.pestName(row.pest))
    column(plotColumn)(row => farm.data.plotName(row.plotId))
    column(affectedColumn)(_.affected)
    column(totalColumn)(_.inspected.fold("Unknown")(_.toString))
    column(rateColumn)(_.infestationRate().fold("Unknown")(rate => f"$rate%.1f".stripSuffix(".0") + "%"))
    totalColumn.setComparator(numberOrder)
    rateColumn.setComparator(numberOrder)

  private val numberOrder: java.util.Comparator[String] =
    (first, second) =>
      def number(text: String): Double = text.stripSuffix("%").replace(',', '.').toDoubleOption.getOrElse(-1.0)
      number(first).compare(number(second))

  private def filtered: List[PestInspection] =
    val searchText = query.getText.replaceAll("(?i)spider +mite", "SpiderMite")
    service.search(searchText, Option(fromDate.getValue), Option(untilDate.getValue))

  private def refresh(): Unit =
    val results = filtered
    def update(box: ComboBox[String], values: List[String]): Unit =
      val previous = Option(box.getValue).filter(values.contains)
      items(box, values, previous.orElse(values.headOption))
    update(byCrop, service.groupByCrop(results).keys.toList.sorted)
    update(byPest, service.groupByPest(results).keys.toList.sorted)
    display()

  private def display(): Unit =
    val results = filtered
    val visible = groups.getSelectionModel.getSelectedIndex match
      case 1 => service.groupByCrop(results).getOrElse(text(byCrop), Nil)
      case 2 => service.groupByPest(results).getOrElse(text(byPest), Nil)
      case _ => results
    val valid = datesValid(fromDate, untilDate)
    count.setText(if visible.size == 1 then "1 inspection" else s"${visible.size} inspections")
    val totals = service.totals(visible)
    count.setTooltip(new Tooltip(totals))
    val grouped = groups.getSelectionModel.getSelectedIndex != 0
    summary.setText(if !valid then "From must be on or before To."
      else if grouped then totals
      else "")
    if editing.exists(item => !visible.contains(item)) then newRecord()
    rows(records, visible.sortBy(_.date).reverse)

  private def populate(row: PestInspection): Unit =
    edit(row, row.inspectionId)
    day.setValue(row.date)
    crop.setValue(row.crop)
    pest.setValue(row.pest)
    samplingMethod.setValue(if row.inspectionMethod.isBlank then UnknownMethod else row.inspectionMethod)
    plot.getSelectionModel.clearSelection()
    farm.data.plots.find(area => row.plotId.contains(area.plotId)).foreach(plot.setValue)
    affected.setText(row.affected.toString)
    inspected.setText(row.inspected.fold("")(_.toString))
    notes.setText(row.notes)

  override protected def clearForm(): Unit =
    records.getSelectionModel.clearSelection()
    day.setValue(LocalDate.now())
    samplingMethod.setValue(service.defaultMethod)
    crop.getSelectionModel.clearSelection()
    pest.getSelectionModel.clearSelection()
    plot.getSelectionModel.clearSelection()
    List(affected, inspected, notes).foreach(_.clear())

  @FXML private[controller] def resetFilters(): Unit =
    query.clear()
    resetDates(fromDate, untilDate)
    groups.getSelectionModel.selectFirst()

  @FXML private[controller] def saveInspection(): Unit =
    val method = text(samplingMethod)
    val result = service.saveInspection(editing, Option(day.getValue), text(crop), text(pest),
      Option(plot.getValue), affected.getText, inspected.getText, notes.getText,
      Some(if method == UnknownMethod then "" else method))
    complete(result, "Inspection saved.")

  override protected def delete(item: PestInspection): Either[FarmError, Unit] = service.delete(item)

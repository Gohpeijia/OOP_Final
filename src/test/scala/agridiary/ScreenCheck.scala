// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Exercise the actual FXML controls against an isolated diary.
package agridiary

import agridiary.service.{CsvFarmRepository, FarmService}
import java.time.LocalDate
import java.util.concurrent.{CompletableFuture, TimeUnit}
import javafx.application.Platform
import javafx.scene.{Node, Parent, Scene}
import scala.reflect.ClassTag
import javafx.scene.chart.{LineChart, PieChart}
import javafx.scene.control.*
import javafx.scene.layout.BorderPane
import javafx.stage.Window
import scala.jdk.CollectionConverters.*
import scala.util.{Failure, Success, Try}

/** Optional display test. Run with Test/runMain agridiary.ScreenCheck on a JavaFX desktop. */
object ScreenCheck:
  /** Load the screens and plot dialogue on the JavaFX thread using an isolated temporary diary. */
  def main(args: Array[String]): Unit =
    val done = new CompletableFuture[Unit]()
    Platform.startup(() => ())
    Platform.runLater: () =>
      Platform.setImplicitExit(false)
      Try(exercise()) match
        case Success(_) => done.complete(())
        case Failure(error) => done.completeExceptionally(error)
      ()
    try done.get(60, TimeUnit.SECONDS)
    finally Platform.exit()

  private def button(root: Parent, text: String): Unit =
    val found = root.lookupAll(".button").asScala.collectFirst:
      case control: Button if control.getText == text => control
    found.getOrElse(sys.error(s"Missing button: $text")).fire()

  // ai-assisted: #14
  // why: Check FXML node types before the tests use screen controls.
  private def control[A <: Node: ClassTag](root: Parent, id: String): A =
    root.lookup("#" + id) match
      case node: A => node
      case _ => sys.error(s"Missing or unexpected control: $id")

  private def select(root: Parent, id: String, index: Int): Unit =
    control[ComboBox[?]](root, id).getSelectionModel.select(index)

  private def typeIn(root: Parent, id: String, text: String): Unit =
    control[TextField](root, id).setText(text)

  private def label(root: Parent, id: String): String = control[Label](root, id).getText

  private def exercise(): Unit = TestDiary.temp: directory =>
    val repository = new CsvFarmRepository(directory)
    val farm = FarmService.open(repository).fold(error => throw error, identity)
    val root = MainApp.layout(farm)
    val scene = new Scene(root)
    scene.getRoot.applyCss()
    scene.getRoot.layout()
    inspectDashboard(root, farm)
    button(root, "Weather")
    weather(root)
    button(root, "Planting")
    control[DatePicker](root, "day").setValue(LocalDate.of(2027, 1, 2))
    select(root, "check", 2)
    select(root, "crop", 2)
    button(root, "Check suitability")
    assert(label(root, "verdict").contains("outside the range for Cucumber"), label(root, "verdict"))
    select(root, "crop", 3)
    assert(label(root, "verdict").startsWith("Suitable for Eggplant"), label(root, "verdict"))
    button(root, "Treatment")
    treatment(root, farm)
    assert(repository.load().toOption.contains(farm.data))
    println("Screen check passed: five screens, plot dialog, both live charts and CSV reload.")

  private def inspectDashboard(root: BorderPane, farm: FarmService): Unit =
    button(root, "Dashboard")
    val dashboard = root.getCenter match
      case screen: Parent => screen
      case _ => sys.error("Missing dashboard")
    assert(label(dashboard, "summary").contains("67"))
    checkChartDetails(dashboard)
    button(root, "Pest analysis")
    val tabs = control[TabPane](root, "groups").getSelectionModel
    tabs.select(2)
    assert(label(root, "count") == "25 inspections")
    typeIn(root, "query", "Spider mites")
    assert(label(root, "count") == "17 inspections")
    button(root, "Clear filters")
    checkPlots(root, dashboard)
    inspection(root)
    button(root, "Dashboard")
    charts(dashboard, 68)
    select(dashboard, "interval", 1)
    select(dashboard, "plot", 0)
    charts(dashboard, farm.data.inspections.count(row => row.plotId.contains(farm.data.plots.head.plotId) && row.affected > 0))
    button(root, "Reset filters")
    charts(dashboard, 68)
    button(root, "Pest analysis")
    editInspection(root)
    charts(dashboard, 67)

  // ai-assisted: #8
  // why: Exercise the shared dialogue through both screens and keep the other selectors intact.
  private def plotDialog(root: Parent): Parent =
    button(root, "Add plot")
    Window.getWindows.asScala.map(_.getScene.getRoot).find(_.getStyleClass.contains("plot-dialog"))
      .getOrElse(sys.error("Missing plot dialog"))

  private def plots(root: Parent): ComboBox[?] =
    control[ComboBox[?]](root, "plot")

  private def checkPlots(root: Parent, dashboard: Parent): Unit =
    typeIn(root, "notes", "Unsaved inspection")
    val dialog = plotDialog(root)
    button(dialog, "Save plot")
    assert(label(dialog, "error").nonEmpty)
    typeIn(dialog, "plotName", "plot d")
    select(dialog, "drainage", 0)
    select(dialog, "sunlight", 0)
    typeIn(dialog, "soilPH", "6.5")
    button(dialog, "Save plot")
    assert(!dialog.getScene.getWindow.isShowing)
    assert(plots(root).getValue.toString == "Plot D")
    assert(plots(dashboard).getItems.size == 4 && plots(dashboard).getSelectionModel.isEmpty)
    assert(control[TextField](root, "notes").getText == "Unsaved inspection")
    button(root, "Planting")
    assert(plots(root).getItems.size == 4 && plots(root).getValue.toString == "Plot A")
    select(root, "plot", 3)
    button(plotDialog(root), "Cancel")
    assert(plots(root).getItems.size == 4 && plots(root).getValue.toString == "Plot D")
    button(root, "Pest analysis")
    button(root, "New")

  private def inspection(root: Parent): Unit =
    // ai-assisted: #16
    // why: Verify that Help toggles the sampling guide without a hover tooltip.
    val methods = control[ComboBox[?]](root, "samplingMethod")
    val help = control[ToggleButton](root, "samplingHelp")
    val guide = control[Label](root, "samplingGuide")
    assert(Option(methods.getTooltip).isEmpty)
    assert(!guide.isVisible && !guide.isManaged)
    help.fire()
    assert(guide.isVisible && guide.isManaged)
    // ai-assisted: #15
    // why: Check that the guide covers every sampling option, including Unknown.
    assert(List("Random sample", "Full inspection", "Systematic sampling", "Unknown").forall(guide.getText.contains))
    help.fire()
    assert(!guide.isVisible && !guide.isManaged)
    assert(methods.getValue == "Random sample")
    assert(methods.getItems.contains("Full inspection") && methods.getItems.contains("Systematic sampling"))
    methods.getSelectionModel.select(methods.getItems.indexOf("Systematic sampling"))
    button(root, "Save")
    assert(label(root, "status").contains("Choose"))
    List("crop", "plot", "pest").foreach(id => select(root, id, 0))
    typeIn(root, "affected", "2")
    typeIn(root, "inspected", "20")
    button(root, "Save")
    assert(label(root, "status").contains("saved"), label(root, "status"))
    button(root, "Clear filters")

  private def editInspection(root: Parent): Unit =
    typeIn(root, "query", "P069")
    val table = control[TableView[?]](root, "records")
    assert(table.getItems.size == 1)
    table.getSelectionModel.selectFirst()
    val methods = control[ComboBox[?]](root, "samplingMethod")
    assert(methods.getValue == "Systematic sampling")
    methods.getSelectionModel.select(methods.getItems.indexOf("Full inspection"))
    typeIn(root, "affected", "0")
    button(root, "Save")
    assert(label(root, "status").contains("saved"), label(root, "status"))
    button(root, "Clear filters")

  // ai-assisted: #12
  // why: Check the tooltips on the actual JavaFX nodes, including replacements after filtering.
  private def checkChartDetails(root: Parent): Unit =
    def tip(node: javafx.scene.Node): String =
      node.getProperties.values().asScala.collectFirst:
        case tooltip: Tooltip => tooltip.getText
      .getOrElse(sys.error("Chart node is missing its tooltip"))
    val pie = control[PieChart](root, "pie")
    val line = control[LineChart[?, ?]](root, "trend")
    def points = line.getData.getFirst.getData
    assert(pie.getData.getFirst.getName.contains("37.3%"))
    assert(tip(pie.getData.getFirst.getNode).contains("25 of 67 sightings (37.3%)"))
    assert(tip(points.getLast.getNode) == "22 Dec 2026\n2 sightings\nAphids: 1\nSlugs: 1")
    select(root, "interval", 1)
    assert(tip(points.getFirst.getNode).contains("15 Nov 2026"))
    select(root, "interval", 2)
    assert(points.size() == 2 && tip(points.getLast.getNode).contains("31 Dec 2026"))
    val from = control[DatePicker](root, "fromDate")
    from.setValue(LocalDate.of(2026, 12, 22))
    assert(tip(points.getFirst.getNode).startsWith("22 Dec 2026"))
    select(root, "pest", 0)
    assert(pie.getData.size() == 1 && tip(pie.getData.getFirst.getNode).contains("100.0%"))
    from.setValue(LocalDate.of(2027, 1, 1))
    assert(points.isEmpty && pie.getData.isEmpty)
    button(root, "Reset filters")
    assert(tip(pie.getData.getFirst.getNode).contains("25 of 67"))

  private def charts(root: Parent, expected: Int): Unit =
    assert(label(root, "summary").contains(s"Sightings: $expected"), label(root, "summary"))
    val pie = control[PieChart](root, "pie")
    val line = control[LineChart[?, ?]](root, "trend")
    assert(pie.getData.asScala.map(_.getPieValue).sum == expected.toDouble)
    assert(line.getData.getFirst.getData.asScala.map(_.getYValue.toString.toInt).sum == expected)

  private def weather(root: Parent): Unit =
    control[DatePicker](root, "day").setValue(LocalDate.of(2027, 1, 2))
    select(root, "condition", 3)
    select(root, "rain", 1)
    assert(root.lookup("#soil").isDisabled)
    button(root, "Save")
    assert(label(root, "status").contains("temperature"), label(root, "status"))
    typeIn(root, "temperature", "33")
    button(root, "Save")
    assert(label(root, "status").contains("saved"), label(root, "status"))

  private def choose(root: Parent, field: String, id: String): Unit =
    val box = control[ComboBox[?]](root, field)
    val index = box.getItems.asScala.indexWhere(_.toString.startsWith(id + " "))
    assert(index >= 0, s"Missing $id in $field")
    box.getSelectionModel.select(index)

  private def treatment(root: Parent, farm: FarmService): Unit =
    checkMissingMethod(root)
    checkLinkedTreatment(root)
    val actionDay = farm.data.inspections.map(_.date).max.plusDays(1)
    checkPendingTreatment(root, farm, actionDay)
    linkNewFollowUp(root, farm, actionDay)

  // ai-assisted: #3
  // why: Check the follow-up hint after the plot is supplied but the sampling method is missing.
  private def checkMissingMethod(root: Parent): Unit =
    val later = control[ComboBox[?]](root, "followUp")
    choose(root, "initial", "P052")
    control[DatePicker](root, "day").setValue(LocalDate.of(2026, 12, 21))
    assert(label(root, "followUpHint").contains("plot and sampling method"))
    button(root, "Pest analysis")
    def editOlder(): Unit =
      typeIn(root, "query", "P052")
      control[TableView[?]](root, "records").getSelectionModel.selectFirst()
      assert(control[ComboBox[?]](root, "samplingMethod").getValue == "Unknown")
    editOlder()
    select(root, "plot", 1)
    typeIn(root, "inspected", "20")
    button(root, "Save")
    button(root, "Treatment")
    assert(label(root, "followUpHint").contains("missing sampling method"), label(root, "followUpHint"))
    assert(later.isDisabled)
    button(root, "Pest analysis")
    editOlder()
    select(root, "samplingMethod", 1)
    button(root, "Save")
    button(root, "Treatment")
    assert(!later.isDisabled)
    choose(root, "followUp", "P067")
    assert(label(root, "comparison").contains("100.0%"))

  private def checkLinkedTreatment(root: Parent): Unit =
    val later = control[ComboBox[?]](root, "followUp")
    val clear = control[Button](root, "clearFollowUp")
    choose(root, "initial", "P067")
    assert(label(root, "advice").contains("No pests"))
    assert(root.lookup("#saveButton").isDisabled && later.isDisabled && clear.isDisabled)
    assert(label(root, "followUpHint").contains("affected plants"))
    control[ListView[?]](root, "records").getSelectionModel.selectLast()
    assert(label(root, "advice").toLowerCase.contains("aphid"))
    assert(label(root, "comparison").contains("60.0%"), label(root, "comparison"))
    button(root, "Clear follow-up")
    assert(clear.isDisabled && label(root, "comparison").contains("pending"))
    choose(root, "followUp", "P066")
    typeIn(root, "notes", "Updated in screen test")
    button(root, "Save")
    assert(label(root, "status").contains("saved"), label(root, "status"))

  // ai-assisted: #3
  // why: Switching to a pending treatment must clear the earlier follow-up selection.
  private def checkPendingTreatment(root: Parent, farm: FarmService, actionDay: LocalDate): Unit =
    val later = control[ComboBox[?]](root, "followUp")
    val clear = control[Button](root, "clearFollowUp")
    choose(root, "initial", "P066")
    control[DatePicker](root, "day").setValue(actionDay)
    assert(later.isDisabled && clear.isDisabled && label(root, "followUpHint").contains("Plot A"),
      label(root, "followUpHint"))
    typeIn(root, "action", "Water spray")
    button(root, "Save")
    assert(label(root, "status").contains("pending"))
    assert(farm.data.treatments.last.followUpInspectionId.isEmpty)
    // Switching from a linked treatment to a pending one must clear the old value.
    val history = control[ListView[?]](root, "records")
    history.getSelectionModel.selectLast()
    assert(Option(later.getValue).nonEmpty && !clear.isDisabled)
    history.getSelectionModel.selectFirst()
    assert(later.isDisabled && Option(later.getValue).isEmpty && clear.isDisabled)
    assert(label(root, "comparison") == "Follow-up pending")
    assert(label(root, "followUpHint").contains("Random sample"))
    button(root, "Save")
    assert(label(root, "status").contains("pending"))
    assert(farm.data.treatments.last.followUpInspectionId.isEmpty)

  private def linkNewFollowUp(root: Parent, farm: FarmService, actionDay: LocalDate): Unit =
    val later = control[ComboBox[?]](root, "followUp")
    val pests = new agridiary.service.PestAnalysisService(farm)
    assert(pests.saveInspection(None, Some(actionDay.plusDays(1)), "Tomato", "Aphids",
      farm.data.plots.headOption, "0", "100", "Recheck").isRight)
    control[ListView[?]](root, "records").getSelectionModel.selectFirst()
    assert(!later.isDisabled)
    choose(root, "followUp", farm.data.inspections.last.inspectionId)
    assert(label(root, "comparison").contains("100.0%"))
    button(root, "Save")
    assert(farm.data.treatments.last.followUpInspectionId.contains(farm.data.inspections.last.inspectionId))

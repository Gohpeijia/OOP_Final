// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Load one diary for all five screens so navigation keeps the same saved records.
package agridiary

import agridiary.controller.*
import agridiary.model.FarmPlot
import agridiary.service.{CsvFarmRepository, FarmService}
import java.nio.file.Path
import javafx.fxml.FXMLLoader
import javafx.scene.Parent
import javafx.scene.control.{Alert, ComboBox}
import javafx.stage.{Modality, Stage}
import javafx.scene.layout.BorderPane
import scalafx.application.JFXApp3
import scalafx.scene.Scene
import scala.util.{Failure, Success}

/** Application entry point. Each screen is loaded once and keeps its own controls. */
object MainApp extends JFXApp3:
  // ai-assisted: #11
  // why: All screens use the project data directory even when sbt starts in a different folder.
  /** Load the project diary and open the window only after a successful read. */
  override def start(): Unit =
    val directory = Path.of(System.getProperty("agridiary.project", "."), "src", "main", "resources",
      "data").toAbsolutePath.normalize()
    val result = FarmService.open(new CsvFarmRepository(directory)).map(buildWindow)
    result match
      case Success(window) => stage = window
      case Failure(problem) =>
        System.err.println(s"Could not start the application: ${problem.getMessage}")
        val alert = new Alert(Alert.AlertType.ERROR)
        alert.setHeaderText("Could not open the application")
        alert.setContentText(s"Check the CSV files in $directory. No records were changed.")
        alert.showAndWait()
        scalafx.application.Platform.exit()

  private def buildWindow(farm: FarmService): JFXApp3.PrimaryStage =
    val frame = layout(farm)
    new JFXApp3.PrimaryStage:
      title = "Crop Pest & Weather Diary"
      // ai-assisted: #6
      // why: Draw the olive title strip once and keep all window actions available.
      delegate.initStyle(javafx.stage.StageStyle.UNDECORATED)
      minWidth = frame.getMinWidth
      minHeight = frame.getMinHeight
      scene = new Scene:
        root = new scalafx.scene.layout.BorderPane(frame)
      WindowFrame.install(frame, delegate)

  /** A single navigation path makes the complete view tree testable without opening a window. */
  private[agridiary] def layout(farm: FarmService): BorderPane =
    def openPlot(box: ComboBox[FarmPlot]): Unit = showPlotDialog(farm, box)
    val screens = Map(
      "PestAnalysis" -> load[Parent]("PestAnalysis", new PestAnalysisController(farm, openPlot)),
      "Weather" -> load[Parent]("Weather", new WeatherController(farm)),
      "Treatment" -> load[Parent]("Treatment", new TreatmentController(farm)),
      "Planting" -> load[Parent]("Planting", new PlantingController(farm, openPlot)),
      "Dashboard" -> load[Parent]("Dashboard", new DashboardController(farm)))
    lazy val container: BorderPane = load[BorderPane]("RootLayout", new RootLayoutController(showScreen))
    def showScreen(screenName: String): Unit = container.setCenter(screens(screenName))
    showScreen("PestAnalysis")
    container

  // ai-assisted: #8
  // why: A modal form preserves the caller's unsaved inspection or planting details.
  private def showPlotDialog(farm: FarmService, box: ComboBox[FarmPlot]): Unit =
    val dialog = new Stage()
    dialog.initOwner(box.getScene.getWindow)
    dialog.initModality(Modality.WINDOW_MODAL)
    dialog.setTitle("Add plot")
    val controller = new PlotDialogController(farm, box.setValue)
    dialog.setScene(new javafx.scene.Scene(load[Parent]("PlotDialog", controller)))
    dialog.setResizable(false)
    dialog.show()

  private def load[A <: Parent](name: String, controller: AnyRef): A =
    val file = getClass.getResource(s"/agridiary/view/$name.fxml")
    val loader = new FXMLLoader(file)
    loader.setControllerFactory(_ => controller)
    loader.load[A]()

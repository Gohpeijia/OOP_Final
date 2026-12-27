// Goh Pei Jia | 25128737
// ai-assisted: #8
// why: Both entry points use one form. A failed save keeps the entered details available.
package agridiary.controller

import agridiary.model.FarmPlot
import agridiary.service.FarmService
import javafx.fxml.FXML
import javafx.scene.control.*
import scala.annotation.nowarn
import scala.compiletime.uninitialized

/** Pass the newly saved plot back to the selector that opened this dialog. */
final class PlotDialogController(farm: FarmService, selectPlot: FarmPlot => Unit):
  import Controls.*
  @FXML @nowarn("msg=unset private variable") private var plotName: TextField = uninitialized
  @FXML @nowarn("msg=unset private variable") private var drainage: ComboBox[String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var sunlight: ComboBox[String] = uninitialized
  @FXML @nowarn("msg=unset private variable") private var irrigation: CheckBox = uninitialized
  @FXML @nowarn("msg=unset private variable") private var soilPH: TextField = uninitialized
  @FXML @nowarn("msg=unset private variable") private var error: Label = uninitialized

  /** Offer the drainage and sunlight values accepted by the service. */
  @FXML private[controller] def initialize(): Unit =
    items(drainage, FarmService.Drainage)
    items(sunlight, FarmService.Sunlight)

  /** Select the plot in the calling screen only after a successful save. */
  @FXML private[controller] def savePlot(): Unit =
    farm.addPlot(plotName.getText, text(drainage), text(sunlight), irrigation.isSelected, soilPH.getText) match
      case Left(problem) => error.setText(problem.message)
      case Right(plot) =>
        selectPlot(plot)
        close()

  /** Dismiss the dialog without changing the caller’s other inputs. */
  @FXML private[controller] def close(): Unit = plotName.getScene.getWindow.hide()

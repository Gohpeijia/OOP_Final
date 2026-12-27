// Goh Pei Jia | 25128737
// ai-assisted: #6
// why: Keep the active worksheet marked and delegate navigation to MainApp.
package agridiary.controller

import javafx.event.ActionEvent
import javafx.fxml.FXML
import javafx.scene.control.Button
import javafx.stage.Stage
import scala.jdk.CollectionConverters.*

/** Route each tab and the three title-bar controls. */
final class RootLayoutController(showScreen: String => Unit):
  /** Switch screens and highlight the active tab. */
  @FXML private[controller] def navigate(event: ActionEvent): Unit =
    event.getSource match
      case selected: Button =>
        showScreen(selected.getId)
        selected.getParent.getChildrenUnmodifiable.asScala.foreach(_.getStyleClass.remove("current"))
        selected.getStyleClass.add("current")
      case _ => ()

  private def window(event: ActionEvent)(action: Stage => Unit): Unit =
    event.getSource match
      case button: Button =>
        button.getScene.getWindow match
          case stage: Stage => action(stage)
          case _ => ()
      case _ => ()

  /** Minimise the window that raised the event. */
  @FXML private[controller] def minimize(event: ActionEvent): Unit = window(event)(_.setIconified(true))
  /** Toggle between maximised and restored window sizes. */
  @FXML private[controller] def maximize(event: ActionEvent): Unit = window(event)(stage => stage.setMaximized(!stage.isMaximized))
  /** Close the window that raised the event. */
  @FXML private[controller] def close(event: ActionEvent): Unit = window(event)(_.close())

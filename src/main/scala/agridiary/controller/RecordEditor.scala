// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Share FXML wiring, selection and save feedback across the editors.
package agridiary.controller

import agridiary.model.FarmError
import javafx.fxml.FXML
// FXMLLoader assigns these fields and invokes handlers by reflection.
import scala.annotation.nowarn
import javafx.scene.control.{Alert, ButtonType, Label}
import scala.compiletime.uninitialized

/** Shared save feedback and confirmation. Failure deliberately keeps the form intact. */
abstract class RecordEditor[A]:
  @FXML @nowarn("msg=unset private variable") private var status: Label = uninitialized
  @FXML @nowarn("msg=unset private variable") private var mode: Label = uninitialized
  private var current: Option[A] = None
  protected def editing: Option[A] = current
  protected def clearForm(): Unit
  protected def delete(item: A): Either[FarmError, Unit]

  protected def edit(item: A, id: String): Unit =
    current = Some(item)
    mode.setText(s"Editing $id")
    status.setText("")

  @FXML protected def newRecord(): Unit =
    current = None
    mode.setText("New record")
    status.setText("")
    clearForm()

  protected def complete(result: Either[FarmError, Unit], success: String): Unit =
    result match
      case Left(error) => status.setText(error.message)
      case Right(_) =>
        newRecord()
        status.setText(success)

  @FXML private[controller] def remove(): Unit =
    editing match
      case None => status.setText("Select a saved row first.")
      case Some(item) =>
        val dialog = new Alert(Alert.AlertType.CONFIRMATION)
        dialog.setHeaderText("Delete the selected record?")
        dialog.setContentText(mode.getText)
        if dialog.showAndWait().filter(_ == ButtonType.OK).isPresent then
          complete(delete(item), "Deleted.")

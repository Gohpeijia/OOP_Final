// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Share FXML wiring, selection and save feedback across the editors.
package agridiary.controller

import agridiary.model.FarmPlot
import agridiary.service.FarmService
import javafx.scene.control.*
import javafx.beans.property.ReadOnlyObjectWrapper
import java.time.LocalDate
import scala.jdk.CollectionConverters.*

/** Shared adapter for FXML controls and type-safe table columns. */
private[controller] object Controls:
  def items[A](box: ComboBox[A], values: List[A], selected: Option[A] = None): Unit =
    box.getItems.setAll(values.asJava)
    box.getSelectionModel.clearSelection()
    selected.filter(values.contains).foreach(box.setValue)

  // ai-assisted: #5
  // why: Keep a filter or draft selection when a different screen adds a plot.
  /** Populate a plot selector and track saved changes for the lifetime of the screen. */
  def plotChoices(box: ComboBox[FarmPlot], farm: FarmService, initial: Option[FarmPlot] = None): Unit =
    items(box, farm.data.plots, initial)
    farm.observe().onChange: (_, before, after) =>
      if before.plots != after.plots then
        val previous = Option(box.getValue)
        items(box, after.plots, previous)

  def text(box: ComboBox[String]): String = Option(box.getValue).getOrElse("")

  def column[A, B](control: TableColumn[A, B])(value: A => B): Unit =
    control.setCellValueFactory(cell => new ReadOnlyObjectWrapper[B](value(cell.getValue)))

  def rows[A](table: TableView[A], values: List[A]): Unit =
    table.getItems.setAll(values.asJava)
    table.sort()

  def changed[A](value: javafx.beans.value.ObservableValue[A])(action: => Unit): Unit =
    value.addListener((_, _, _) => action)

  def selected[A](selection: SelectionModel[A])(action: A => Unit): Unit =
    selection.selectedItemProperty().addListener((_, _, row) => Option(row).foreach(action))

  def resetDates(first: DatePicker, last: DatePicker): Unit =
    // The JavaFX converter clears an optional date from its empty display string.
    List(first, last).foreach(picker => picker.setValue(picker.getConverter.fromString("")))

  def datesValid(first: DatePicker, last: DatePicker): Boolean =
    Option(first.getValue).forall(from => Option(last.getValue).forall(!_.isBefore(from)))

  def latest(days: List[LocalDate]): LocalDate = days.maxOption.getOrElse(LocalDate.now())

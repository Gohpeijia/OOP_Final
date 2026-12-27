// Goh Pei Jia | 25128737
// ai-assisted: #6
// why: Keep dates sortable, and number visible rows after filtering or sorting.
package agridiary.controller

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javafx.scene.control.*
import javafx.scene.layout.Region
import javafx.util.converter.LocalDateStringConverter
import scala.jdk.CollectionConverters.*

/** Shared presentation for the inspection and weather sheets. */
private[controller] object Workbook:
  private val DateFormat = DateTimeFormatter.ofPattern("dd MMM uuuu", Locale.ENGLISH)

  /** Show the same date format in all pickers. */
  def dates(pickers: DatePicker*): Unit =
    pickers.foreach(_.setConverter(new LocalDateStringConverter(DateFormat, DateFormat)))

  /** Display a readable pest name without changing its stored key. */
  def pestName(name: String): String = if name == "SpiderMites" then "Spider mites" else name

  /** Convert between stored pest keys and labels for choice boxes. */
  def pestChoices(boxes: ComboBox[String]*): Unit =
    val names = new javafx.util.StringConverter[String]:
      override def toString(name: String): String = Option(name).fold("")(pestName)
      override def fromString(text: String): String = if text == "Spider mites" then "SpiderMites" else text
    boxes.foreach(_.setConverter(names))

  /** Apply row numbers, date formatting and sort indicators to a diary table. */
  def sheet[A](table: TableView[A], numbers: TableColumn[A, A], day: TableColumn[A, LocalDate]): Unit =
    table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS)
    Controls.column(numbers)(identity)
    numbers.setCellFactory(_ => new TableCell[A, A]:
      override def updateItem(item: A, empty: Boolean): Unit =
        super.updateItem(item, empty)
        setText(if empty then "" else (getIndex + 1).toString))
    day.setCellFactory(_ => new TableCell[A, LocalDate]:
      override def updateItem(item: LocalDate, empty: Boolean): Unit =
        super.updateItem(item, empty)
        setText(if empty then "" else DateFormat.format(item)))
    table.getColumns.asScala.filter(_.isSortable).foreach: column =>
      val arrow = new Region()
      arrow.getStyleClass.add("sort-cue")
      column.setGraphic(arrow)
      column.setReorderable(false)
    table.getSortOrder.addListener(new javafx.collections.ListChangeListener[TableColumn[A, ?]]:
      override def onChanged(change: javafx.collections.ListChangeListener.Change[? <: TableColumn[A, ?]]): Unit =
        table.getColumns.asScala.filter(_.isSortable).foreach: column =>
          val cue = column.getGraphic
          val unsorted = !table.getSortOrder.contains(column)
          cue.setVisible(unsorted)
          cue.setManaged(unsorted))

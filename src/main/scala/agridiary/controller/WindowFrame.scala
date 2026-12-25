// Goh Pei Jia | 25128737
// ai-assisted: #2
// why: Preserve moving, resizing and window commands when using the workbook title bar.
package agridiary.controller

import javafx.scene.{Cursor, Parent}
import javafx.scene.input.MouseEvent
import javafx.scene.control.Button
import javafx.stage.{Screen, Stage}

/** Window operations are separate from screen navigation and diary data. */
private[agridiary] object WindowFrame:
  private val Edge = 5
  private val DoubleClick = 2

  /** The FXML can also load in Scene Builder, where there is no application window. */
  def install(root: Parent, window: Stage): Unit =
    val title = root.lookup("#titleBar")
    val area = Screen.getPrimary.getVisualBounds
    window.setWidth(math.min(root.prefWidth(-1), area.getWidth))
    window.setHeight(math.min(root.prefHeight(-1), area.getHeight))
    title.setOnMouseClicked(event =>
      if event.isPrimaryButtonDown || event.getButton == javafx.scene.input.MouseButton.PRIMARY then
        if event.getClickCount == DoubleClick then window.setMaximized(!window.isMaximized))
    title.setOnMousePressed(event =>
      val offsetX = event.getSceneX
      val offsetY = event.getSceneY
      title.setOnMouseDragged(drag =>
        if drag.isPrimaryButtonDown && !window.isMaximized then
          window.setX(drag.getScreenX - offsetX)
          window.setY(drag.getScreenY - offsetY)))
    root.lookup("#maximize") match
      case button: Button =>
        window.maximizedProperty().addListener((_, _, expanded) =>
          button.setText(if expanded then "❐" else "□"))
      case _ => ()
    enableResize(root, window)

  private def edge(event: MouseEvent, stage: Stage): Cursor =
    val left = event.getSceneX < Edge
    val right = event.getSceneX >= stage.getWidth - Edge
    val top = event.getSceneY < Edge
    val bottom = event.getSceneY >= stage.getHeight - Edge
    if stage.isMaximized then Cursor.DEFAULT
    else if top && left then Cursor.NW_RESIZE
    else if top && right then Cursor.NE_RESIZE
    else if bottom && left then Cursor.SW_RESIZE
    else if bottom && right then Cursor.SE_RESIZE
    else if top then Cursor.N_RESIZE
    else if bottom then Cursor.S_RESIZE
    else if left then Cursor.W_RESIZE
    else if right then Cursor.E_RESIZE
    else Cursor.DEFAULT

  private def enableResize(root: Parent, stage: Stage): Unit =
    var resize: Option[MouseEvent => Unit] = None
    root.addEventFilter(MouseEvent.MOUSE_MOVED, event =>
      val cursor = edge(event, stage)
      root.setCursor(cursor))
    root.addEventFilter(MouseEvent.MOUSE_PRESSED, event =>
      val cursor = edge(event, stage)
      if cursor != Cursor.DEFAULT && event.isPrimaryButtonDown then
        resize = Some(resizer(stage, cursor, event))
        event.consume())
    root.addEventFilter(MouseEvent.MOUSE_DRAGGED, event =>
      resize.foreach: action =>
        action(event)
        event.consume())
    root.addEventFilter(MouseEvent.MOUSE_RELEASED, event =>
      if resize.nonEmpty then
        resize = None
        event.consume())

  private def resizer(stage: Stage, cursor: Cursor, start: MouseEvent): MouseEvent => Unit =
    val left = Set(Cursor.W_RESIZE, Cursor.NW_RESIZE, Cursor.SW_RESIZE).contains(cursor)
    val right = Set(Cursor.E_RESIZE, Cursor.NE_RESIZE, Cursor.SE_RESIZE).contains(cursor)
    val top = Set(Cursor.N_RESIZE, Cursor.NW_RESIZE, Cursor.NE_RESIZE).contains(cursor)
    val bottom = Set(Cursor.S_RESIZE, Cursor.SW_RESIZE, Cursor.SE_RESIZE).contains(cursor)
    val (width, height) = (stage.getWidth, stage.getHeight)
    val (originX, originY) = (stage.getX, stage.getY)
    drag =>
      val dx = drag.getScreenX - start.getScreenX
      val dy = drag.getScreenY - start.getScreenY
      if left || right then
        val next = math.max(stage.getMinWidth, width + (if left then -dx else dx))
        if left then stage.setX(originX + width - next)
        stage.setWidth(next)
      if top || bottom then
        val next = math.max(stage.getMinHeight, height + (if top then -dy else dy))
        if top then stage.setY(originY + height - next)
        stage.setHeight(next)

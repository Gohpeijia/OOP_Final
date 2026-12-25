// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Keep diary data and treatment rules independent of ScalaFX and disk access.
package agridiary.model

/** Errors that can be shown without leaking an exception or a file path. */
sealed trait FarmError:
  /** A message suitable for the form that initiated the action. */
  def message: String

/** Validation and storage errors have different recovery actions. */
object FarmError:
  /** A field or link needs correcting before saving. */
  final case class Invalid(message: String) extends FarmError

  /** Keep the old state and the unsaved form on disk failure. */
  case object Storage extends FarmError:
    override val message: String = "Could not save. Close any open CSV in Excel and check the project data folder permissions."

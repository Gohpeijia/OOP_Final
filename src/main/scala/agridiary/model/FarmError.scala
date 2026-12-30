// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Separate invalid form input from storage failures so the editor can explain each problem.
package agridiary.model

/** Errors that can be shown without leaking an exception or a file path. */
sealed trait FarmError:
  /** A message suitable for the form that initiated the action. */
  def message: String

/** Validation and storage errors have different recovery actions. */
object FarmError:
  /** A field or link needs correcting before saving. */
  final case class Invalid(message: String) extends FarmError

  // ai-assisted: #18
  // why: A conflicting save needs a fresh copy of the diary before the user can retry.
  /** Another editor saved newer data. */
  case object Conflict extends FarmError:
    override val message: String = "The diary changed on disk. Copy your edits and reopen the app before saving."

  /** Keep the old state and the unsaved form on disk failure. */
  case object Storage extends FarmError:
    override val message: String = "Could not save. Close any open CSV in Excel and check the project data folder permissions."

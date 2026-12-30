// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Use the same storage contract for CSV files and in-memory tests.
package agridiary.model

import java.util.ConcurrentModificationException
import scala.util.Try

/** Storage boundary for both local files and isolated tests. */
trait Repository[T]:
  /** Load the last committed state. */
  def load(): Try[T]

  /** Commit a complete state or report the IO failure. */
  def save(data: T): Try[Unit]

  // ai-assisted: #18
  // why: Check the saved version before writing so an older editor cannot overwrite a newer change.
  /** Implementations that already read during save can reuse that read. */
  def saveIfUnchanged(expected: T, data: T): Try[Unit] =
    load().map(current => checkVersion(expected, current)).flatMap(_ => save(data))

  /** Reject stale edits without publishing the proposed state. */
  protected final def checkVersion(expected: T, current: T): Unit =
    if expected != current then throw new ConcurrentModificationException("The saved diary has changed.")

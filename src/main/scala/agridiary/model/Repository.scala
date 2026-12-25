// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Keep diary data and treatment rules independent of ScalaFX and disk access.
package agridiary.model

import scala.util.Try

/** Storage boundary for both local files and isolated tests. */
trait Repository[T]:
  /** Load the last committed state. */
  def load(): Try[T]

  /** Commit a complete state or report the IO failure. */
  def save(data: T): Try[Unit]

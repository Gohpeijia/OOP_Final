// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Keep CSV quoting and parsing independent of the individual record types.
package agridiary.service

import java.nio.file.{Files, Path, StandardCopyOption}
import scala.util.Using

/** UTF-8, one record per line. Quotes and commas are valid within a user's notes. */
private[service] object CsvTable:
  type Row = Map[String, String]

  private def parse(line: String): List[String] =
    val fields = List.newBuilder[String]
    val field = new StringBuilder
    val chars = line.iterator.buffered
    var quoted = false
    var closed = false
    while chars.hasNext do
      chars.next() match
        case '"' if quoted && chars.headOption.contains('"') =>
          chars.next()
          field.append('"')
        case '"' if quoted =>
          quoted = false
          closed = true
        case '"' =>
          require(field.isEmpty && !closed, "Unexpected quote in CSV field")
          quoted = true
        case ',' if !quoted =>
          fields += field.result()
          field.clear()
          closed = false
        case ch =>
          require(!closed, "Unexpected text after quoted CSV field")
          field.append(ch)
    require(!quoted, "Unclosed CSV field")
    fields += field.result()
    fields.result()

  private def encode(value: String): String =
    require(!value.exists(ch => ch == '\n' || ch == '\r'), "Use one line per field")
    if value.exists(ch => ch == ',' || ch == '"') then
      "\"" + value.replace("\"", "\"\"") + "\""
    else value

  // ai-assisted: #14
  // why: Reject missing, duplicated or unexpected columns before a save could discard data.
  /** Check headers and row widths before exposing any records. */
  def read(path: Path, expected: String): List[Row] =
    Using.resource(Files.newBufferedReader(path)): input =>
      val lines = Iterator.continually(Option(input.readLine())).takeWhile(_.nonEmpty).flatten.filter(_.nonEmpty)
      val header = parse(lines.next().stripPrefix("\uFEFF"))
      require(header.sorted == parse(expected).sorted, s"Unexpected columns in ${path.getFileName}")
      lines.map: line =>
        val values = parse(line)
        require(values.size == header.size, "Incorrect CSV column count")
        header.zip(values).toMap
      .toList

  /** Replace only after every row has been encoded and written successfully. */
  def write(path: Path, header: String, rows: List[List[String]]): Unit =
    val lines = header :: rows.map(_.map(encode).mkString(","))
    val directory = path.getParent
    val temp = Files.createTempFile(directory, "diary-", ".tmp")
    try
      Files.writeString(temp, lines.mkString("", "\n", "\n"))
      Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
      ()
    finally
      Files.deleteIfExists(temp)
      ()

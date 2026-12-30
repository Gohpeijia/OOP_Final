// Goh Pei Jia | 25128737
// ai-assisted: #14
// why: Check the same business rules through different callers and storage implementations.
package agridiary

import agridiary.model.*
import agridiary.service.*
import java.nio.file.Files
import java.time.LocalDate

/** Regression tests for cross-screen rules and repository boundaries. */
final class IntegritySuite extends munit.FunSuite:
  private val End = LocalDate.of(2026, 12, 22)
  private lazy val sample = TestDiary.temp: directory =>
    new CsvFarmRepository(directory).load().fold(error => fail(error.toString), identity)

  private def open(data: FarmData = sample): FarmService =
    FarmService.open(new TestDiary.Memory(data)).fold(error => fail(error.toString), identity)

  private def inspection(id: String): PestInspection = sample.inspection(id).getOrElse(fail(id))

  // ai-assisted: #18
  // why: Reproduce two editors saving from the same starting point without touching the project CSVs.
  test("a second diary cannot silently overwrite a newer saved row"):
    TestDiary.temp: directory =>
      def start() = FarmService.open(new CsvFarmRepository(directory)).fold(e => fail(e.toString), identity)
      val first = start()
      val second = start()
      val before = second.data
      assert(first.addPlot("North", "Good", "Full", true, "6.5").isRight)
      val saved = second.addPlot("South", "Good", "Full", true, "6.5")
      assertEquals(saved, Left(FarmError.Conflict))
      assertEquals(second.data, before)
      assert(second.save().isFailure)
      assertEquals(start().data, first.data)

  // ai-assisted: #18
  // why: Protect both ends of a treatment link when an edited inspection loses required details.
  test("an edit cannot remove the sample size from a linked original inspection"):
    val farm = open()
    val initial = inspection("P061")
    val saved = new PestAnalysisService(farm).saveInspection(Some(initial), Some(initial.date),
      initial.crop, initial.pest, sample.plots.find(p => initial.plotId.contains(p.plotId)),
      initial.affected.toString, "", initial.notes)
    assert(saved.isLeft)
    assertEquals(farm.data, sample)

  test("follow-ups require a sample size and a known method on both inspections"):
    val initial = inspection("P061")
    val later = inspection("P067")
    val treatments = new TreatmentService(open())
    val actionDay = End.minusDays(1)
    val incomplete = initial.copy(inspected = None)
    assertEquals(treatments.followUpPlan(Some(incomplete), Some(actionDay)),
      TreatmentService.FollowUp.Incomplete(initial.inspectionId, List("sample size")))
    assert(treatments.candidates(incomplete, actionDay).isEmpty)
    val legacy = later.copy(source = "Original", inspected = None)
    val diary = open(sample.copy(inspections = List(initial, legacy), treatments = Nil))
    assert(new TreatmentService(diary).candidates(initial, actionDay).isEmpty)
    val unknown = initial.copy(inspectionMethod = "Unknown")
    assertEquals(treatments.compareRates(unknown, later.copy(inspectionMethod = "Unknown")), None)

  // ai-assisted: #18
  // why: Catch invalid crop limits on load and check that fractional limits survive formatting.
  test("a crop table needs unique names and finite ordered temperature ranges"):
    val crop = sample.requirements.head
    val invalid = List(Nil, List(crop, crop.copy(crop = crop.crop.toUpperCase)),
      List(crop.copy(crop = " ")), List(crop.copy(minTemperatureC = Double.NaN)),
      List(crop.copy(maxTemperatureC = Double.PositiveInfinity)), List(crop.copy(minTemperatureC = 40)))
    invalid.foreach: rows =>
      assert(FarmService.open(new TestDiary.Memory(sample.copy(requirements = rows))).isFailure)

  test("a fractional crop limit stays visible in the planting checklist"):
    val crop = sample.requirements.head.copy(minTemperatureC = 28.4)
    val planting = new PlantingService(open())
    assert(planting.assessPlot(crop, sample.plots.head, End, "Workable").startsWith("Caution"))
    val lines = planting.buildChecklist(crop, sample.plots.head, End, planting.methods.head)
    assert(lines.exists(_.contains("28.4")))

  // ai-assisted: #18
  // why: Equal infestation rates should display zero reduction without a minus sign.
  test("identical infestation rates display a zero reduction without a negative sign"):
    val initial = inspection("P059")
    val later = inspection("P066").copy(affected = initial.affected)
    val result = new TreatmentService(open()).outcome(initial, Some(later))
    assert(result.contains("Relative reduction: 0.0%"), result)

  test("an invalid snapshot cannot enter through a replacement repository"):
    val invalid = sample.plots.head.copy(soilPH = Double.NaN)
    val data = sample.copy(plots = invalid :: sample.plots.tail)
    assert(FarmService.open(new TestDiary.Memory(data)).isFailure)

  test("the CSV repository rejects a broken link before writing any bytes"):
    TestDiary.temp: directory =>
      val path = directory.resolve("treatments.csv")
      val before = Files.readString(path)
      val invalid = sample.treatments.head.copy(followUpInspectionId = Some("P067"))
      val repository = new CsvFarmRepository(directory)
      assert(repository.save(sample.copy(treatments = invalid :: sample.treatments.tail)).isFailure)
      assertEquals(Files.readString(path), before)

  test("duplicate headers and contradictory weather cannot silently change a file"):
    TestDiary.temp: directory =>
      val path = directory.resolve("weather.csv")
      val repository = new CsvFarmRepository(directory)
      val before = Files.readString(path)
      val invalid = sample.weather.head.copy(weather = "Rain", rainLevel = "Heavy", soil = "Dry")
      assert(repository.save(sample.copy(weather = invalid :: sample.weather.tail)).isFailure)
      assertEquals(Files.readString(path), before)
      val broken = before.replace("notes,source", "notes,notes")
      Files.writeString(path, broken)
      assert(repository.load().isFailure)
      assert(repository.save(sample).isFailure)
      assertEquals(Files.readString(path), broken)

  test("CSV weather rows need a finite temperature and invalid data is never overwritten"):
    TestDiary.temp: directory =>
      val path = directory.resolve("weather.csv")
      val repository = new CsvFarmRepository(directory)
      val before = Files.readString(path)
      List("", "NaN", "Infinity", "hot").foreach: reading =>
        val broken = before.replace("Workable,28,Farm observation", s"Workable,$reading,Farm observation")
        Files.writeString(path, broken)
        assert(repository.load().failed.toOption.exists(_.getMessage.contains("W044")))
        assert(repository.save(sample).isFailure)
        assertEquals(Files.readString(path), broken)

  test("malformed quotes cannot be silently removed from a CSV field"):
    TestDiary.temp: directory =>
      val path = directory.resolve("plots.csv")
      val clean = Files.readString(path)
      val repository = new CsvFarmRepository(directory)
      List("Pl\"ot\" A", "\"Plot\" A", "\"Plot A").foreach: invalidName =>
        val broken = clean.replace("Plot A", invalidName)
        Files.writeString(path, broken)
        assert(repository.load().isFailure)
        assertEquals(Files.readString(path), broken)

  test("a failed save never notifies observers and a successful one notifies once"):
    def notifications(failSave: Boolean): Int =
      val store = new TestDiary.Memory(sample, failSave)
      val farm = FarmService.open(store).fold(error => fail(error.toString), identity)
      var events = 0
      farm.observe().onChange((_, _, _) => events += 1)
      val saved = farm.addPlot("Plot D", "Good", "Full", true, "6.5")
      assertEquals(saved.isLeft, failSave)
      assertEquals(store.load().toOption, Some(farm.data))
      events
    assertEquals(notifications(true), 0)
    assertEquals(notifications(false), 1)

  test("a seven-day window excludes the previous week and future observations"):
    val prototype = sample.weather.head
    val records = List(-7, -6, 0, 1).map(offset => prototype.copy(weatherId = s"W$offset", date = End.plusDays(offset)))
    val data = sample.copy(weather = records)
    val farm = open(data)
    assertEquals(data.weatherWeek(End).map(_.date), List(End.minusDays(6), End))
    assert(new WeatherService(farm).summariseWeek(End).contains("Observed days: 2"))
    val service = new PlantingService(farm)
    val list = service.buildChecklist(data.requirements.head, data.plots.head, End, service.methods.head)
    assert(list.exists(_.contains("2 observed, 0 rainy, 5 missing")))

  test("weather affects advice independently of follow-up eligibility"):
    val first = inspection("P061")
    val service = new TreatmentService(open(sample.copy(weather = Nil)))
    assert(service.recommend(first).contains("No weather"))
    val plan = service.followUpPlan(Some(first), Some(End.minusDays(1)))
    assertEquals(plan, TreatmentService.FollowUp.Available(List(inspection("P067"))))
    assertEquals(service.followUpPlan(Some(inspection("P067")), Some(End)), TreatmentService.FollowUp.NoSighting)
    assertEquals(service.followUpPlan(Some(first), Some(first.date.minusDays(1))), TreatmentService.FollowUp.InvalidDate)

  test("the search and dashboard agree on single dates, empty ranges and displayed pest names"):
    val farm = open()
    val searches = new PestAnalysisService(farm)
    val charts = new DashboardService(farm)
    val start = Some(End.minusDays(2))
    val rows = searches.search("Spider mites", start, start)
    val report = charts.report(start, start, None, Some("SpiderMites"), None, DashboardService.Monthly)
    assert(rows.nonEmpty)
    assertEquals(report.total, rows.count(_.isSighting))
    assertEquals(report.percentage("SpiderMites"), 100.0)
    assertEquals(report.periodBounds(End.withDayOfMonth(1)), (End.minusDays(2), End.minusDays(2)))
    val empty = charts.report(Some(End), start, None, None, None, DashboardService.Daily)
    assert(!empty.range.isValid)
    assertEquals(empty.percentage("SpiderMites"), 0.0)
    assertEquals(empty.trend, Nil)

  test("the two group selectors share the filtered sightings and leave zero checks in the main tab"):
    val service = new PestAnalysisService(open())
    val result = service.results("", Some(End), Some(End))
    assertEquals(result.all.size, 3)
    assertEquals(result.byCrop.values.flatten.toSet, result.byPest.values.flatten.toSet)
    assertEquals(result.byPest.values.flatten.map(_.inspectionId).toSet, Set("P066", "P068"))

  test("the same Monday groups sightings across New Year and excludes zero checks"):
    val monday = LocalDate.of(2026, 12, 28)
    val rows = List(inspection("P061").copy(date = monday), inspection("P062").copy(date = monday.plusDays(4)),
      inspection("P067").copy(date = monday.plusDays(5)))
    val service = new DashboardService(open(sample.copy(inspections = rows, treatments = Nil)))
    val report = service.report(None, Some(monday.plusDays(4)), None, None, None, DashboardService.Weekly)
    assertEquals(service.groupByWeek(rows), Map(monday -> 2))
    assertEquals(report.trend, List(monday -> 2))
    assertEquals(report.periodBounds(monday), (monday, monday.plusDays(4)))

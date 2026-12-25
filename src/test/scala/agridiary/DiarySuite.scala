// Goh Pei Jia | 25128737
// ai-assisted: #1
// why: Exercise the sample data, failure paths and persistence without modifying the project CSVs.
package agridiary

import agridiary.model.*
import agridiary.service.*
import java.nio.file.{Files, Path}
import java.time.LocalDate
import scala.util.{Failure, Success, Try}
import scala.jdk.CollectionConverters.*

/** Exercise services without starting the GUI or using the user's working files. */
final class DiarySuite extends munit.FunSuite:
  private val Today = LocalDate.of(2026, 12, 22)
  private val Tomorrow = Today.plusDays(1)
  private def value[A](result: Try[A]): A = result.fold(problem => fail(problem.toString), identity)
  private def temp[A](work: Path => A): A =
    val dir = Files.createTempDirectory("agridiary-test-")
    try
      TestDiary.prepare(dir)
      work(dir)
    finally
      scala.util.Using.resource(Files.list(dir))(_.iterator().asScala.foreach(path => Files.deleteIfExists(path)))
      Files.deleteIfExists(dir)
      ()

  private def repository(directory: Path) =
    new CsvFarmRepository(directory)

  private lazy val sample = temp(dir => value(repository(dir).load()))

  private class Memory(failSave: Boolean) extends Repository[FarmData]:
    private var snapshot = sample
    override def load(): Try[FarmData] = Success(snapshot)
    override def save(data: FarmData): Try[Unit] =
      if failSave then Failure(new java.io.IOException("Simulated failure"))
      else
        snapshot = data
        Success(())

  private def open(failSave: Boolean = false): FarmService =
    value(FarmService.open(new Memory(failSave)))

  private def row(id: String): PestInspection = sample.inspection(id).getOrElse(fail(id))
  private def add(farm: FarmService, affected: String, total: String, notes: String = "") =
    new PestAnalysisService(farm).saveInspection(None, Some(Tomorrow), "Chilli", "Aphids",
      sample.plots.headOption, affected, total, notes)

  test("read the five starting tables and retain unknown counts"):
    assertEquals(sample.inspections.size, 68)
    assertEquals(sample.weather.size, 44)
    assertEquals(sample.plots.size, 3)
    assertEquals(sample.requirements.size, 4)
    val expectedIds = scala.util.Using.resource(scala.io.Source.fromResource("data/treatments.csv")): file =>
      file.getLines().drop(1).filterNot(_.endsWith(",User")).map(_.takeWhile(_ != ',')).toList
    assertEquals(sample.treatments.map(_.treatmentId), expectedIds)
    assertEquals(row("P063").infestationRate(), None)
    assertEquals(row("P067").infestationRate(), Some(0.0))

  // ai-assisted: #3
  // why: Keep the sample chronological while protecting references when a later entry is backdated.
  test("sample IDs follow inspection dates and backdated additions keep existing links"):
    val inspections = sample.inspections
    val dates = inspections.map(_.date)
    assertEquals(dates, dates.sorted)
    assertEquals(inspections.map(_.inspectionId), (1 to inspections.size).toList.map(n => f"P$n%03d"))
    val farm = open()
    val earlier = LocalDate.of(2026, 11, 8)
    val saved = new PestAnalysisService(farm).saveInspection(None, Some(earlier), "Tomato",
      "Aphids", sample.plots.headOption, "1", "10", "Backdated check")
    assert(saved.isRight)
    assertEquals(farm.data.inspection("P069").map(_.date), Some(earlier))
    assertEquals(farm.data.inspections.take(inspections.size), inspections)
    assertEquals(farm.data.treatments, sample.treatments)

  // ai-assisted: #4
  // why: Only the sample is numbered by date. A backdated entry must keep existing IDs stable.
  test("weather sample IDs follow dates and later additions take the next ID"):
    val days = sample.weather
    assertEquals(days.map(_.date), days.map(_.date).sorted)
    assertEquals(days.map(_.weatherId), (1 to days.size).toList.map(n => f"W$n%03d"))
    val farm = open()
    val earlier = LocalDate.of(2026, 11, 8)
    val saved = new WeatherService(farm).saveWeather(None, Some(earlier), "Hot", "", "Dry", "")
    assert(saved.isRight)
    assertEquals(farm.data.weather.find(_.date == earlier).map(_.weatherId), Some("W045"))
    assertEquals(farm.data.weather.take(days.size), days)

  // ai-assisted: #5
  // why: A new plot must keep the same ID through CSV reloads and later inspections.
  test("new plots and linked inspections survive a restart"):
    temp: directory =>
      def reopen = value(FarmService.open(repository(directory)))
      val farm = reopen
      val name = "North, \"Lower\" Bed"
      val created = farm.addPlot("  north, \"lower\" bed  ", "Good", "Full", true, "6.5")
      val plot = created.fold(problem => fail(problem.message), identity)
      assertEquals(plot, FarmPlot("PL004", name, "Good", "Full", true, 6.5, "User"))
      val saved = new PestAnalysisService(farm).saveInspection(None, Some(Tomorrow),
        "Tomato", "Aphids", Some(plot), "1", "5", "")
      assert(saved.isRight)
      val restored = reopen
      assertEquals(restored.data, farm.data)
      assertEquals(restored.data.inspections.last.plotId, Some("PL004"))
      assertEquals(new DashboardService(restored).report(None, None, None, None, Some(plot), "Daily").trend,
        List(Tomorrow -> 1))
      assertEquals(restored.addPlot("South", "Poor", "Shade", false, "7").map(_.plotId), Right("PL005"))
      assertEquals(reopen.data, restored.data)

  test("old and new plot names use the same capitalisation without changing IDs"):
    temp: directory =>
      val path = directory.resolve("plots.csv")
      val original = value(FarmService.open(repository(directory)))
      assert(original.addPlot("Plot D", "Good", "Full", false, "7").isRight)
      Files.writeString(path, Files.readString(path).replace("Plot D", "plot D"))
      val farm = value(FarmService.open(repository(directory)))
      assertEquals(farm.data.plotName(Some("PL004")), "Plot D")
      assert(farm.addPlot("PLOT d", "Good", "Full", false, "7").isLeft)
      val added = farm.addPlot("north  PLOT e", "Good", "Full", true, "6.5")
      assertEquals(added.map(_.plotName), Right("North Plot E"))
      val csv = Files.readString(path)
      assert(csv.contains("PL004,Plot D,"))
      assert(csv.contains("PL005,North Plot E,"))

  test("a missing project file cannot be replaced with a different copy"):
    TestDiary.files.foreach: name =>
      temp: directory =>
        val repo = repository(directory)
        val before = value(repo.load())
        val path = directory.resolve(name)
        Files.delete(path)
        assert(repo.load().isFailure)
        assert(repo.save(before).isFailure)
        assert(Files.notExists(path))

  test("weather edits preserve the original measurements and source by ID"):
    temp: directory =>
      val farm = value(FarmService.open(repository(directory)))
      val weather = new WeatherService(farm)
      val record = farm.data.weather.find(_.weatherId == "W044")
      assert(weather.saveWeather(record, Some(Today), "Cloudy", "", "Workable", "Updated").isRight)
      val csv = Files.readString(directory.resolve("weather.csv"))
      assert(csv.contains("W044,2026-12-22,Cloudy,None,Workable,28,0,9,74,Updated,Demo"))
      assert(value(repository(directory).load()).weather == farm.data.weather)

  test("invalid or duplicate plots leave the diary unchanged"):
    val farm = open()
    List(" ", " pLot a ").foreach: name =>
      assert(farm.addPlot(name, "Good", "Full", false, "6.5").isLeft)
    List("", "abc", "-1", "14.1", "NaN", "Infinity").foreach: ph =>
      assert(farm.addPlot("Plot D", "Good", "Full", false, ph).isLeft)
    assert(farm.addPlot("Plot D", "", "Full", true, "6").isLeft)
    assert(farm.addPlot("Plot D", "Good", "", true, "6").isLeft)
    assertEquals(farm.data, sample)

  test("storage failure does not publish a new plot"):
    val farm = open(failSave = true)
    assertEquals(farm.addPlot("Plot D", "Good", "Full", true, "6.5"), Left(FarmError.Storage))
    assertEquals(farm.data, sample)

  test("both charts count sightings, not zero checks or affected plants"):
    val chart = new DashboardService(open())
    val report = chart.report(None, None, None, None, None, "Weekly")
    assertEquals(report.byPest, Map("Aphids" -> 25, "Slugs" -> 25, "SpiderMites" -> 17))
    assertEquals(report.trend.map(_._2).sum, 67)
    assert(report.trend.forall(_._1.getDayOfWeek.getValue == 1))
    assert(report.summary.contains("320") && report.summary.contains("Rainy days: 12"))

  test("crop and plot filters do not hide farm-wide rain"):
    val report = new DashboardService(open()).report(None, None, Some("Tomato"), Some("Aphids"),
      sample.plots.headOption, "Monthly")
    val matching = sample.inspections.count(row => row.plotId.contains("PL001") && row.crop == "Tomato" &&
      row.pest == "Aphids" && row.affected > 0 && row.date.getMonth == Today.getMonth)
    assertEquals(report.trend, List(Today.withDayOfMonth(1) -> matching))
    assert(report.summary.contains("Rainy days: 12"))

  test("empty, nonnumeric, negative and impossible counts fail without publishing"):
    val farm = open()
    List(("", "12"), ("bad", "7"), ("3", "0"), ("-1", "5"), ("6", "5")).foreach: (affected, total) =>
      assert(add(farm, affected, total).isLeft)
    assertEquals(farm.data, sample)

  test("new records require a plot and a sample size"):
    val pests = new PestAnalysisService(open())
    assert(pests.saveInspection(None, Some(Today), "Tomato", "Slugs", None, "2", "8", "").isLeft)
    assert(add(open(), "1", "").isLeft)

  test("add, edit and delete update the dashboard and grouped lists"):
    val farm = open()
    val pests = new PestAnalysisService(farm)
    val dashboard = new DashboardService(farm)
    def report = dashboard.report(Some(Tomorrow), Some(Tomorrow), None, None, None, "Daily")
    assert(add(farm, "1", "10").isRight)
    val added = farm.data.inspections.last
    assertEquals(report.trend, List(Tomorrow -> 1))
    assertEquals(pests.groupByPest()("Aphids").size, 26)
    assert(pests.saveInspection(Some(added), Some(Tomorrow), "Chilli", "Aphids",
      sample.plots.headOption, "0", "10", "checked").isRight)
    assert(report.byPest.isEmpty && report.trend.isEmpty)
    assert(pests.delete(added).isRight)
    assertEquals(farm.data, sample)

  test("failed disk write leaves state unchanged"):
    val farm = open(failSave = true)
    assertEquals(add(farm, "2", "10"), Left(FarmError.Storage))
    assertEquals(farm.data, sample)

  test("editing today's weather is allowed and duplicates are blocked"):
    val farm = open()
    val weather = new WeatherService(farm)
    val today = farm.data.weather.find(_.date == Today)
    assert(weather.saveWeather(None, Some(Today), "Rain", "Light", "Dry", "").isLeft)
    assert(weather.saveWeather(today, Some(Today), "Rain", "Heavy", "Dry", "").isRight)
    assertEquals(farm.data.weather.find(_.date == Today).map(_.soil), Some("Wet"))
    assert(weather.saveWeather(None, Some(Tomorrow), "Hot", "Light", "Dry", "").isRight)
    assertEquals(farm.data.weather.last.rainLevel, "None")

  test("a plot alone cannot identify the sampling method, but a confirmed method enables matching"):
    temp: directory =>
      val farm = value(FarmService.open(repository(directory)))
      val pests = new PestAnalysisService(farm)
      val treatments = new TreatmentService(farm)
      val actionDay = LocalDate.of(2026, 12, 21)
      val plot = farm.data.plots.find(_.plotId == "PL002")
      def original = farm.data.inspection("P052").get
      def update(method: Option[String]) =
        pests.saveInspection(Some(original), Some(original.date), "Cucumber", "Slugs",
          plot, "4", "20", "Rechecked", method)
      assert(update(None).isRight)
      assertEquals(original.inspectionMethod, "")
      assert(treatments.candidates(original, actionDay).isEmpty)
      assert(update(Some("Random sample")).isRight)
      assert(treatments.candidates(original, actionDay).exists(_.inspectionId == "P067"))
      assertEquals(value(repository(directory).load()).inspection("P052"), Some(original))

  test("full and systematic inspections reload and only match their own sampling method"):
    temp: directory =>
      val farm = value(FarmService.open(repository(directory)))
      val pests = new PestAnalysisService(farm)
      val methods = List("Full inspection", "Systematic sampling")
      for day <- List(Today, Tomorrow); method <- methods do
        assert(pests.saveInspection(None, Some(day), "Tomato", "Aphids", farm.data.plots.headOption,
          "2", "20", "", Some(method)).isRight)
      val reopened = value(FarmService.open(repository(directory)))
      val treatments = new TreatmentService(reopened)
      val initial = reopened.data.inspections.takeRight(4).take(2)
      assertEquals(initial.map(_.inspectionMethod), methods)
      initial.foreach: first =>
        val matches = treatments.candidates(first, Today)
        assertEquals(matches.map(_.inspectionMethod), List(first.inspectionMethod))

  test("the action date is excluded and the following day is eligible"):
    val farm = open()
    val first = row("P059")
    val check = row("P066")
    val treatments = new TreatmentService(farm)
    assert(!treatments.candidates(first, check.date).contains(check))
    assert(treatments.candidates(first, check.date.minusDays(1)).contains(check))

  test("protect both ends of treatment links"):
    val pests = new PestAnalysisService(open())
    assert(pests.delete(row("P059")).isLeft)
    assert(pests.delete(row("P066")).isLeft)

  test("T001 separates percentage points from relative reduction"):
    val service = new TreatmentService(open())
    assertEquals(service.compareRates(row("P059"), row("P066")), Some(-15.0))
    assert(service.outcome(row("P059"), Some(row("P066"))).contains("60.0%"))
    assert(service.outcome(row("P064"), None).contains("pending"))
    assertEquals(service.compareRates(row("P059"), row("P067")), None)

  test("the selected pest and available weather determine advice"):
    val service = new TreatmentService(open())
    assert(service.recommend(row("P059")).contains("aphid"))
    assert(service.recommend(row("P060")).contains("slug"))
    assert(service.recommend(row("P064")).contains("mite"))
    assert(service.recommend(row("P064").copy(date = Tomorrow)).contains("No weather"))

  test("a direct soil check overrides weather and missing dates are acknowledged"):
    val service = new PlantingService(open())
    val plot = sample.plots.head
    assert(service.assessPlot(plot, Tomorrow, service.soilChecks.head).startsWith("Insufficient"))
    assert(service.assessPlot(plot, Today, "Wet").startsWith("Postpone"))
    assert(service.assessPlot(plot, Tomorrow, "Workable").startsWith("Suitable"))
    val checklist = service.buildChecklist(sample.requirements.head, plot, Today, service.methods.head)
    assert(checklist.exists(_.contains("Aphids")))

  test("reopen three edited CSV files including quotes, commas and non-ASCII notes"):
    temp: directory =>
      def contents = TestDiary.files.map(name => name -> Files.readString(directory.resolve(name))).toMap
      val before = contents
      def reopen = value(FarmService.open(repository(directory)))
      val farm = reopen
      val note = "Check, \"north\" plot · 番茄"
      assert(add(farm, "2", "12", note).isRight)
      assert(new WeatherService(farm).saveWeather(None, Some(Tomorrow), "Rain", "Light", "Dry", note).isRight)
      assert(new TreatmentService(farm).record(None, Some(row("P059")), Some(Today.minusDays(1)),
        "Checked, again", Some(row("P066")), Some(Tomorrow), note).isRight)
      assertEquals(reopen.data, farm.data)
      assertEquals(reopen.data.weather.last.soil, "Partially Wet")
      val after = contents
      assertEquals(after.keySet.filter(name => before(name) != after(name)),
        Set("pestInspections.csv", "weather.csv", "treatments.csv"))
      assertEquals(scala.util.Using.resource(Files.list(directory))(_.count()), 5L)

  test("bad CSV is reported instead of silently replacing saved data"):
    temp: directory =>
      val path = directory.resolve("weather.csv")
      Files.writeString(path, "weatherId,date\nW001,broken\n")
      assert(repository(directory).load().isFailure)
      assert(Files.readString(path).contains("broken"))

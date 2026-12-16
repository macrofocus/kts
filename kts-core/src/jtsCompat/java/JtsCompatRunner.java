import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.runner.Description;
import org.junit.runner.JUnitCore;
import org.junit.runner.notification.Failure;
import org.junit.runner.notification.RunListener;

/**
 * Runs every *Test class found in a directory (JTS's unit tests, as JTS compiled them, or remapped to KTS) and records
 * the outcome of each test as {@code PASS <test>}, {@code FAIL <test> <exception class>} or {@code IGNORED <test>},
 * so that runs against different implementations (jts-core and kts-core) can be compared test by test. A class that
 * cannot be loaded or run is recorded as {@code FAIL LOADFAIL(<class>)} or {@code FAIL RUNFAIL(<class>)}.
 * <p>
 * Usage: {@code JtsCompatRunner <classesDir> <resultsFile> <logFile>}
 */
public class JtsCompatRunner {
  public static void main(String[] args) throws IOException {
    Path classesDir = new File(args[0]).toPath();
    List<String> classNames = new ArrayList<>();
    try (Stream<Path> paths = Files.walk(classesDir)) {
      paths.map(p -> classesDir.relativize(p).toString())
          .filter(p -> p.endsWith("Test.class") && !p.contains("$"))
          .map(p -> p.substring(0, p.length() - ".class".length()).replace(File.separatorChar, '.'))
          .sorted()
          .forEach(classNames::add);
    }

    Map<String, String> results = new TreeMap<>();
    PrintStream out = System.out;
    try (PrintStream log = new PrintStream(new FileOutputStream(args[2]), true, "UTF-8")) {
      // The tests print a lot; keep it out of the build output
      System.setOut(log);
      System.setErr(log);
      JUnitCore core = new JUnitCore();
      core.addListener(new RunListener() {
        @Override
        public void testStarted(Description d) {
          results.put(d.getDisplayName(), "PASS");
        }

        @Override
        public void testFailure(Failure f) {
          results.put(f.getDescription().getDisplayName(), "FAIL\t" + f.getException().getClass().getName());
          log.println("FAIL " + f.getDescription().getDisplayName());
          f.getException().printStackTrace(log);
        }

        @Override
        public void testAssumptionFailure(Failure f) {
          results.put(f.getDescription().getDisplayName(), "IGNORED");
        }

        @Override
        public void testIgnored(Description d) {
          results.put(d.getDisplayName(), "IGNORED");
        }
      });
      for (String name : classNames) {
        Class<?> c;
        try {
          c = Class.forName(name);
        } catch (Throwable t) {
          results.put("LOADFAIL(" + name + ")", "FAIL\t" + t.getClass().getName());
          t.printStackTrace(log);
          continue;
        }
        if (Modifier.isAbstract(c.getModifiers())) continue;
        try {
          core.run(c);
        } catch (Throwable t) {
          results.put("RUNFAIL(" + name + ")", "FAIL\t" + t.getClass().getName());
          t.printStackTrace(log);
        }
      }
    } finally {
      System.setOut(out);
    }
    List<String> lines = new ArrayList<>();
    results.forEach((test, outcome) -> {
      int tab = outcome.indexOf('\t');
      lines.add(tab < 0 ? outcome + "\t" + test : outcome.substring(0, tab) + "\t" + test + outcome.substring(tab));
    });
    Files.write(new File(args[1]).toPath(), lines);
    // Some tests leave non-daemon threads behind
    System.exit(0);
  }
}

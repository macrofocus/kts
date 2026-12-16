import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.locationtech.jtstest.testrunner.Test;
import org.locationtech.jtstest.testrunner.TestCase;
import org.locationtech.jtstest.testrunner.TestReader;
import org.locationtech.jtstest.testrunner.TestRun;

/**
 * Runs JTS's XML conformance suite (the testxml directory of JTS's modules/tests, every file, which is more than
 * JTS's own CoreGeometryXMLTest runs) with JTS's TestReader and Test, and records the outcome of each test as
 * {@code PASS <file>#<case>#<test> <operation>}, {@code FAIL ...} or {@code EXC ... <exception class>}, so that runs
 * against jts-core and kts-core can be compared test by test.
 * <p>
 * Usage: {@code JtsXmlCompatRunner <testxmlDir> <resultsFile> <logFile>}
 */
public class JtsXmlCompatRunner {
  public static void main(String[] args) throws IOException {
    Path root = new File(args[0]).toPath();
    List<File> files = new ArrayList<>();
    try (Stream<Path> paths = Files.walk(root)) {
      paths.filter(p -> p.toString().endsWith(".xml")).sorted().forEach(p -> files.add(p.toFile()));
    }

    List<String> results = new ArrayList<>();
    PrintStream out = System.out;
    try (PrintStream log = new PrintStream(new FileOutputStream(args[2]), true, "UTF-8")) {
      System.setOut(log);
      System.setErr(log);
      // Each file read and each test run on its own, so that an Error (a NoSuchMethodError, say), which JTS's
      // TestEngine does not catch, fails one test and not the whole suite
      for (File file : files) {
        String name = root.relativize(file.toPath()).toString().replace(File.separatorChar, '/');
        TestReader reader = new TestReader();
        TestRun run;
        try {
          run = reader.createTestRun(file, 1);
        } catch (Throwable t) {
          results.add("EXC\t" + name + "\t" + t.getClass().getName());
          t.printStackTrace(log);
          continue;
        }
        for (Object problem : reader.getParsingProblems()) {
          log.println("PARSE " + name + ": " + problem);
        }
        if (!reader.getParsingProblems().isEmpty()) {
          results.add("PARSE\t" + name + "\t" + reader.getParsingProblems().size());
        }
        if (run == null) continue;
        for (TestCase testCase : run.getTestCases()) {
          for (Test test : testCase.getTests()) {
            String id = name + "#" + testCase.getCaseIndex() + "#" + test.getTestIndex() + "\t" + test.getOperation();
            Throwable error;
            try {
              test.run();
              error = test.getException();
            } catch (Throwable t) {
              error = t;
            }
            if (error != null) {
              results.add("EXC\t" + id + "\t" + error.getClass().getName());
              log.println("EXC " + id + " (" + testCase.getDescription() + ")");
              error.printStackTrace(log);
            } else if (test.isPassed()) {
              results.add("PASS\t" + id);
            } else {
              results.add("FAIL\t" + id);
              log.println("FAIL " + id + " (" + testCase.getDescription() + ")");
            }
          }
        }
      }
    } finally {
      System.setOut(out);
    }
    results.sort(null);
    Files.write(new File(args[1]).toPath(), results);
    System.exit(0);
  }
}

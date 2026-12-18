package com.grahambartley.shared.gradle;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

public final class GametestFailures {

  private record Outcome(String tag, String level, String title) {}

  private static final List<Outcome> OUTCOMES =
      List.of(
          new Outcome("failure", "error", "Gametest failed"),
          new Outcome("skipped", "warning", "Optional gametest failed"));

  private GametestFailures() {}

  public static void main(String[] args) {
    if (args.length != 1) {
      throw new IllegalArgumentException("Usage: GametestFailures <gametest report>");
    }
    lines(Path.of(args[0])).forEach(System.out::println);
  }

  public static List<String> lines(Path report) {
    if (!Files.isRegularFile(report)) {
      return List.of("No gametest report at " + report + ".");
    }
    NodeList cases;
    try {
      DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
      factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
      factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
      cases = factory.newDocumentBuilder().parse(report.toFile()).getElementsByTagName("testcase");
    } catch (IOException | ParserConfigurationException | SAXException e) {
      return List.of("Gametest report at " + report + " could not be read: " + e.getMessage());
    }
    List<String> lines = new ArrayList<>();
    for (int at = 0; at < cases.getLength(); at++) {
      Element test = (Element) cases.item(at);
      for (Outcome outcome : OUTCOMES) {
        NodeList found = test.getElementsByTagName(outcome.tag());
        for (int each = 0; each < found.getLength(); each++) {
          Element result = (Element) found.item(each);
          lines.add(
              "::"
                  + outcome.level()
                  + " title="
                  + outcome.title()
                  + "::"
                  + test.getAttribute("name")
                  + ": "
                  + oneLine(result.getAttribute("message")));
        }
      }
    }
    return lines.isEmpty() ? List.of("No failed gametests in " + report + ".") : lines;
  }

  static String oneLine(String text) {
    String words = text.strip().replaceAll("\\s+", " ");
    return (words.isEmpty() ? "no message" : words).replace("%", "%25");
  }
}

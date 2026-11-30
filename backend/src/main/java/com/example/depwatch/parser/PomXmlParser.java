package com.example.depwatch.parser;

import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Parses Maven pom.xml files.
 *
 * Security: external entities are disabled (XXE prevention). The parser refuses any DOCTYPE
 * declaration entirely. This is verified by {@code PomXmlParserXxeTest}.
 */
@Component
class PomXmlParser implements ManifestParser {

    @Override
    public Ecosystem ecosystem() {
        return Ecosystem.MAVEN;
    }

    @Override
    public List<Dependency> parse(InputStream in) throws ManifestParseException {
        try {
            Document doc = secureBuilder().parse(in);
            doc.getDocumentElement().normalize();

            // Collect <properties> so we can resolve ${...} version placeholders
            Map<String, String> properties = extractProperties(doc);

            List<Dependency> deps = new ArrayList<>();
            NodeList nodes = doc.getElementsByTagName("dependency");
            for (int i = 0; i < nodes.getLength(); i++) {
                Element el = (Element) nodes.item(i);
                String groupId    = text(el, "groupId");
                String artifactId = text(el, "artifactId");
                String rawVersion = text(el, "version");

                if (groupId == null || artifactId == null) continue;
                String name = groupId + ":" + artifactId;
                String version = resolve(rawVersion, properties);
                deps.add(new Dependency(name, version));
            }
            return deps;
        } catch (SAXException e) {
            throw new ManifestParseException("Invalid or disallowed XML in pom.xml: " + e.getMessage(), e);
        } catch (IOException e) {
            throw new ManifestParseException("Could not read pom.xml", e);
        } catch (ParserConfigurationException e) {
            throw new ManifestParseException("XML parser configuration error", e);
        }
    }

    // --- helpers ---

    static DocumentBuilder secureBuilder() throws ParserConfigurationException {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        // Disable DOCTYPE entirely — prevents XXE, Billion Laughs, and SSRF via SYSTEM entities
        f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        f.setXIncludeAware(false);
        f.setExpandEntityReferences(false);
        return f.newDocumentBuilder();
    }

    private Map<String, String> extractProperties(Document doc) {
        Map<String, String> props = new HashMap<>();
        NodeList propNodes = doc.getElementsByTagName("properties");
        for (int i = 0; i < propNodes.getLength(); i++) {
            Element propsEl = (Element) propNodes.item(i);
            var children = propsEl.getChildNodes();
            for (int j = 0; j < children.getLength(); j++) {
                if (children.item(j) instanceof Element child) {
                    props.put(child.getTagName(), child.getTextContent().trim());
                }
            }
        }
        return props;
    }

    /** Resolves a {@code ${property}} reference or returns the literal value. Returns null if unresolvable. */
    private String resolve(String raw, Map<String, String> props) {
        if (raw == null || raw.isBlank()) return null;
        raw = raw.trim();
        if (raw.startsWith("${") && raw.endsWith("}")) {
            String key = raw.substring(2, raw.length() - 1);
            return props.get(key); // null if not found → reported as UNKNOWN
        }
        return raw;
    }

    private String text(Element parent, String tag) {
        NodeList nl = parent.getElementsByTagName(tag);
        if (nl.getLength() == 0) return null;
        String v = nl.item(0).getTextContent();
        return v == null || v.isBlank() ? null : v.trim();
    }
}

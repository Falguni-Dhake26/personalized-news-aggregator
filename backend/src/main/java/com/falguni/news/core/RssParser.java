package com.falguni.news.core;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

/** Reads an RSS feed safely. DOCTYPE is blocked, which stops XXE attacks. */
public final class RssParser {

    public record Item(String title, String link, String summary, String imageUrl, Instant publishedAt) {
    }

    private RssParser() {
    }

    public static List<Item> parse(InputStream xml, Instant now) throws IOException {
        NodeList nodes;
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setXIncludeAware(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setErrorHandler(new DefaultHandler());
            nodes = builder.parse(xml).getElementsByTagName("item");
        } catch (ParserConfigurationException | SAXException e) {
            throw new IOException("Not a valid RSS feed: " + e.getMessage(), e);
        }
        List<Item> items = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            Element item = (Element) nodes.item(i);
            String title = cut(clean(child(item, "title")), 300);
            String link = child(item, "link").trim();
            if (title.isEmpty() || link.length() > 700 || !link.matches("https?://.+")) {
                continue;
            }
            items.add(new Item(title, link, cut(clean(child(item, "description")), 600), image(item), date(child(item, "pubDate"), now)));
        }
        return items;
    }

    private static String child(Element parent, String tag) {
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (tag.equals(node.getNodeName())) {
                return node.getTextContent();
            }
        }
        return "";
    }

    private static String image(Element item) {
        for (String tag : new String[] {"media:content", "media:thumbnail", "enclosure"}) {
            NodeList nodes = item.getElementsByTagName(tag);
            for (int i = 0; i < nodes.getLength(); i++) {
                Element element = (Element) nodes.item(i);
                String type = element.getAttribute("type");
                String url = element.getAttribute("url").trim().replaceFirst("^http://", "https://");
                if (url.startsWith("https://") && url.length() <= 1000 && (type.isEmpty() || type.startsWith("image"))) {
                    return url;
                }
            }
        }
        return null;
    }

    private static Instant date(String text, Instant now) {
        try {
            Instant date = ZonedDateTime.parse(text.trim(), DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
            return date.isAfter(now) ? now : date;
        } catch (DateTimeParseException e) {
            return now;
        }
    }

    static String clean(String html) {
        return html.replaceAll("(?s)<[^>]*>", " ")
                .replace("&nbsp;", " ").replace("&quot;", "\"").replace("&#39;", "'").replace("&#039;", "'")
                .replace("&rsquo;", "’").replace("&lsquo;", "‘").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
                .replaceAll("\\s+", " ").trim();
    }

    private static String cut(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }
}

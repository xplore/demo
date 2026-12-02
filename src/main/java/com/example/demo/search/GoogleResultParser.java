package com.example.demo.search;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

public class GoogleResultParser {

	private static final int MAX_RESULTS = 10;

	public List<SearchResult> parse(String html) {
		return parse(Jsoup.parse(html));
	}

	public List<SearchResult> parse(Document document) {
		Map<String, SearchResult> unique = new LinkedHashMap<>();
		for (Element heading : document.select("h3")) {
			addResult(unique, heading.closest("a[href]"), heading.text(), snippetNear(heading));
			if (unique.size() >= MAX_RESULTS) {
				break;
			}
		}
		if (unique.isEmpty()) {
			for (Element link : document.select("a[href]")) {
				Element title = link.selectFirst(".BNeawe");
				if (title == null) {
					continue;
				}
				addResult(unique, link, title.text(), snippetNear(link));
				if (unique.size() >= MAX_RESULTS) {
					break;
				}
			}
		}
		return List.copyOf(unique.values());
	}

	private void addResult(Map<String, SearchResult> unique, Element link, String title, String snippet) {
		if (link == null) {
			return;
		}
		String normalizedTitle = title == null ? "" : title.trim();
		String url = normalizeUrl(link.attr("href"));
		if (normalizedTitle.isEmpty() || url == null) {
			return;
		}
		unique.putIfAbsent(url, new SearchResult(normalizedTitle, url, snippet == null ? "" : snippet.trim()));
	}

	private String snippetNear(Element start) {
		Element node = start;
		for (int depth = 0; depth < 6 && node != null; depth++) {
			Element snippet = node.selectFirst(".VwiC3b, .lEBKkf, div.BNeawe.s3v9rd");
			if (snippet != null) {
				String text = snippet.text().trim();
				if (!text.isEmpty() && !text.equals(start.text().trim())) {
					return text;
				}
			}
			node = node.parent();
		}
		return "";
	}

	String normalizeUrl(String href) {
		if (href == null || href.isBlank()) {
			return null;
		}
		String url = href.trim();
		if (url.startsWith("/url?")) {
			url = "https://www.google.com" + url;
		}
		try {
			URI uri = URI.create(url);
			String host = uri.getHost();
			if (host != null && isGoogleHost(host) && "/url".equals(uri.getPath())) {
				String target = queryParam(uri.getRawQuery(), "q");
				if (target == null || target.isBlank()) {
					return null;
				}
				url = target;
			}
		}
		catch (IllegalArgumentException ex) {
			return null;
		}
		if (!url.startsWith("http://") && !url.startsWith("https://")) {
			return null;
		}
		try {
			String host = URI.create(url).getHost();
			if (host == null || isGoogleHost(host)) {
				return null;
			}
			return url;
		}
		catch (IllegalArgumentException ex) {
			return null;
		}
	}

	private String queryParam(String rawQuery, String name) {
		if (rawQuery == null) {
			return null;
		}
		for (String pair : rawQuery.split("&")) {
			int separator = pair.indexOf('=');
			if (separator < 0) {
				continue;
			}
			if (name.equals(pair.substring(0, separator))) {
				return URLDecoder.decode(pair.substring(separator + 1), StandardCharsets.UTF_8);
			}
		}
		return null;
	}

	private boolean isGoogleHost(String host) {
		String normalized = host.toLowerCase(Locale.ROOT);
		return normalized.equals("google.com")
				|| normalized.endsWith(".google.com")
				|| normalized.startsWith("google.")
				|| normalized.contains(".google.")
				|| normalized.contains("gstatic.com")
				|| normalized.contains("googleusercontent.com");
	}

}

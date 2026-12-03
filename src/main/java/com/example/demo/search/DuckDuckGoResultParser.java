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

public class DuckDuckGoResultParser {

	private static final int MAX_RESULTS = 10;

	public List<SearchResult> parse(String html) {
		Document document = Jsoup.parse(html);
		Map<String, SearchResult> unique = new LinkedHashMap<>();
		for (Element link : document.select("a.result__a")) {
			String title = link.text().trim();
			String url = normalizeUrl(link.attr("href"));
			if (title.isEmpty() || url == null) {
				continue;
			}
			String snippet = snippetFor(link);
			unique.putIfAbsent(url, new SearchResult(title, url, snippet));
			if (unique.size() >= MAX_RESULTS) {
				break;
			}
		}
		return List.copyOf(unique.values());
	}

	private String snippetFor(Element titleLink) {
		Element result = titleLink.closest(".result");
		if (result == null) {
			return "";
		}
		Element snippet = result.selectFirst("a.result__snippet");
		if (snippet == null) {
			return "";
		}
		String text = snippet.text().trim();
		return text.equals(titleLink.text().trim()) ? "" : text;
	}

	String normalizeUrl(String href) {
		if (href == null || href.isBlank()) {
			return null;
		}
		String url = href.trim();
		if (url.startsWith("//")) {
			url = "https:" + url;
		}
		try {
			URI uri = URI.create(url);
			String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
			if (host.endsWith("duckduckgo.com") && uri.getPath() != null && uri.getPath().startsWith("/l/")) {
				String target = queryParam(uri.getRawQuery(), "uddg");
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
			if (host == null || host.toLowerCase(Locale.ROOT).endsWith("duckduckgo.com")) {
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

}

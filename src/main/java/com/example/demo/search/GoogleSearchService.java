package com.example.demo.search;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.PlaywrightException;
import com.microsoft.playwright.options.WaitUntilState;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class GoogleSearchService {

	private static final Logger log = LoggerFactory.getLogger(GoogleSearchService.class);

	private final GoogleResultParser parser = new GoogleResultParser();

	public List<SearchResult> search(String query) {
		String url = "https://www.google.com/search?hl=en&num=10&pws=0&q="
				+ URLEncoder.encode(query, StandardCharsets.UTF_8);
		Document document = Jsoup.parse(render(url));
		if (isBlocked(document)) {
			throw new SearchException(
					"Google asked for a human check and did not return results. Wait a little while and try the search again.");
		}
		if (document.title() != null && document.title().contains("Before you continue")) {
			throw new SearchException("Google asked for cookie consent and did not return search results.");
		}
		List<SearchResult> results = parser.parse(document);
		if (results.isEmpty()) {
			log.warn("Google returned no parseable results. Page title: {}", document.title());
		}
		return results;
	}

	private String render(String url) {
		try {
			return renderWith("chrome", url);
		}
		catch (PlaywrightException chromeFailure) {
			log.warn("Chrome could not load Google search: {}", chromeFailure.getMessage());
			try {
				return renderWith("msedge", url);
			}
			catch (PlaywrightException edgeFailure) {
				throw new SearchException("Could not open Chrome or Edge to run the Google search.", edgeFailure);
			}
		}
	}

	private String renderWith(String channel, String url) {
		try (Playwright playwright = Playwright.create(new Playwright.CreateOptions()
			.setEnv(Map.of("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1")))) {
			BrowserType.LaunchOptions options = new BrowserType.LaunchOptions()
				.setChannel(channel)
				.setHeadless(true)
				.setArgs(List.of("--disable-gpu", "--no-first-run", "--disable-extensions"));
			try (Browser browser = playwright.chromium().launch(options)) {
				Browser.NewContextOptions contextOptions = new Browser.NewContextOptions()
					.setLocale("en-US")
					.setUserAgent(
							"Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36");
				try (BrowserContext context = browser.newContext(contextOptions)) {
					Page page = context.newPage();
					page.navigate(url, new Page.NavigateOptions().setTimeout(20_000).setWaitUntil(WaitUntilState.DOMCONTENTLOADED));
					dismissConsent(page);
					try {
						page.waitForSelector("h3", new Page.WaitForSelectorOptions().setTimeout(12_000));
					}
					catch (PlaywrightException ignored) {
						log.debug("Search results did not appear before the wait ended");
					}
					return page.content();
				}
			}
		}
	}

	private void dismissConsent(Page page) {
		var reject = page.locator("input[value='Reject all']");
		if (reject.count() == 0) {
			return;
		}
		reject.first().click();
		try {
			page.waitForSelector("h3", new Page.WaitForSelectorOptions().setTimeout(12_000));
		}
		catch (PlaywrightException ignored) {
			log.debug("Results did not appear after dismissing Google consent");
		}
	}

	private boolean isBlocked(Document document) {
		String text = document.text();
		return text.contains("unusual traffic") || text.contains("Our systems have detected");
	}

}

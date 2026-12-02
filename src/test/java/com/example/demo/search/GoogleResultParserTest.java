package com.example.demo.search;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GoogleResultParserTest {

	private final GoogleResultParser parser = new GoogleResultParser();

	@Test
	void parsesTitlesLinksAndSnippets() {
		String html = """
				<html><head><title>spring boot - Google Search</title></head><body>
				<div>
				  <a href="https://spring.io/projects/spring-boot"><h3>Spring Boot</h3></a>
				  <div class="VwiC3b">Spring Boot makes it easy to create stand-alone applications.</div>
				</div>
				<div>
				  <a href="/url?q=https://example.com/guide&amp;sa=U&amp;ved=0"><h3>Example Guide</h3></a>
				  <div class="VwiC3b">A short guide.</div>
				</div>
				<div>
				  <a href="https://www.google.com/preferences"><h3>Settings</h3></a>
				</div>
				</body></html>
				""";

		assertThat(parser.parse(html)).containsExactly(
				new SearchResult("Spring Boot", "https://spring.io/projects/spring-boot",
						"Spring Boot makes it easy to create stand-alone applications."),
				new SearchResult("Example Guide", "https://example.com/guide", "A short guide."));
	}

	@Test
	void parsesBasicHtmlResults() {
		String html = """
				<html><body>
				<a href="https://example.com/a"><div class="BNeawe vvjwJb">Basic Result</div></a>
				<div class="BNeawe s3v9rd">Basic snippet</div>
				</body></html>
				""";

		assertThat(parser.parse(html)).containsExactly(
				new SearchResult("Basic Result", "https://example.com/a", "Basic snippet"));
	}

}

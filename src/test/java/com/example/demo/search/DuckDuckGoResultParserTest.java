package com.example.demo.search;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DuckDuckGoResultParserTest {

	private final DuckDuckGoResultParser parser = new DuckDuckGoResultParser();

	@Test
	void parsesTitlesLinksAndSnippets() {
		String html = """
				<html><body>
				<div class="result">
				  <h2><a class="result__a" href="//duckduckgo.com/l/?uddg=https%3A%2F%2Fspring.io%2Fprojects%2Fspring-boot&amp;rut=abc">Spring Boot</a></h2>
				  <a class="result__snippet" href="//duckduckgo.com/l/?uddg=https%3A%2F%2Fspring.io%2Fprojects%2Fspring-boot&amp;rut=abc">Spring Boot makes it easy to create stand-alone applications.</a>
				</div>
				<div class="result">
				  <h2><a class="result__a" href="https://example.com/guide">Example Guide</a></h2>
				  <a class="result__snippet" href="https://example.com/guide">A short guide.</a>
				</div>
				<div class="result">
				  <h2><a class="result__a" href="https://duckduckgo.com/settings">Settings</a></h2>
				</div>
				</body></html>
				""";

		assertThat(parser.parse(html)).containsExactly(
				new SearchResult("Spring Boot", "https://spring.io/projects/spring-boot",
						"Spring Boot makes it easy to create stand-alone applications."),
				new SearchResult("Example Guide", "https://example.com/guide", "A short guide."));
	}

}

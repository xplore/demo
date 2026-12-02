package com.example.demo.web;

import java.util.List;

import com.example.demo.search.GoogleSearchService;
import com.example.demo.search.SearchException;
import com.example.demo.search.SearchResult;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class SearchController {

	private final GoogleSearchService searchService;

	public SearchController(GoogleSearchService searchService) {
		this.searchService = searchService;
	}

	@GetMapping("/")
	public String search(@RequestParam(name = "q", required = false) String query, Model model) {
		String text = query == null ? "" : query.trim();
		model.addAttribute("query", text);
		model.addAttribute("results", List.of());
		if (text.isEmpty()) {
			return "index";
		}
		if (text.length() > 200) {
			model.addAttribute("error", "Search text must be 200 characters or fewer.");
			return "index";
		}
		try {
			List<SearchResult> results = searchService.search(text);
			model.addAttribute("results", results);
			if (results.isEmpty()) {
				model.addAttribute("message", "No results found.");
			}
		}
		catch (SearchException ex) {
			model.addAttribute("error", ex.getMessage());
		}
		return "index";
	}

}

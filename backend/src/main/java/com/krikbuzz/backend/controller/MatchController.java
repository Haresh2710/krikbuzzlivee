
package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.model.Match;
import com.krikbuzz.backend.repository.MatchRepository;

import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/matches")
@CrossOrigin(origins = {"http://localhost:5173", "https://krikbuzz-live-direct.vercel.app"})
public class MatchController {

    private final MatchRepository matchRepository;

    public MatchController(MatchRepository matchRepository) {
        this.matchRepository = matchRepository;
    }

    // Get all matches
    @GetMapping
    public List<Match> getAllMatches() {
        return matchRepository.findAll();
    }

    // Get a match by ID
    @GetMapping("/{id}")
    public Match getMatchById(@PathVariable String id) {
        return matchRepository.findById(id).orElse(null);
    }

    // Create a match
    @PostMapping
    public Match createMatch(@RequestBody Match match) {
        return matchRepository.save(match);
    }
}

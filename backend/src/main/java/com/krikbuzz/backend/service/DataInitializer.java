
package com.krikbuzz.backend.service;

import com.krikbuzz.backend.model.Match;
import com.krikbuzz.backend.repository.MatchRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final MatchRepository matchRepository;

    public DataInitializer(MatchRepository matchRepository) {
        this.matchRepository = matchRepository;
    }

    @Override
    public void run(String... args) {

        if (matchRepository.findById("demo").isEmpty()) {

            Match demoMatch = new Match(
                "demo",
                "India",
                "Australia",
                156,
                3,
                18.2,
                "LIVE"
            );

            matchRepository.save(demoMatch);

            System.out.println("Krikbuzz demo match created!");
        } else {
            System.out.println("Krikbuzz demo match already exists!");
        }
    }
}

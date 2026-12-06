package net.distant.cosmos.api.universe.loader;

import java.util.List;

public record LoadReport(int scapes, int bodies, List<Failure> failures) {

    public record Failure(String file, String message) {}

    public boolean clean() {
        return failures.isEmpty();
    }
}

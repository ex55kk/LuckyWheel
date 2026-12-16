package com.luckywheel;

import java.util.List;
import java.util.UUID;

record Candidate(String id, String name, double weight, int color, int ink, UUID player, List<String> rewards) {
    Candidate { rewards=List.copyOf(rewards); }
}
